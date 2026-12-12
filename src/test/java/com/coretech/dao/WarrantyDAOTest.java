package com.coretech.dao;

import com.coretech.entity.WarrantyRequest;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp WarrantyDAO trực tiếp trên QLBHDTnew (dọn sạch mọi phiếu tạm trong finally)
class WarrantyDAOTest {

    private final WarrantyDAO warrantyDAO = new WarrantyDAO();

    @Test
    void docDuLieuMauLocTheoTuKhoaLoaiTrangThaiVaFindById_napDuTransient() {
        Map<String, Long> summary = warrantyDAO.countSummary();
        assertTrue(summary.get("ALL") >= 2, "Phải có ít nhất 2 phiếu mẫu trong QLBHDTnew");
        assertTrue(summary.get(WarrantyRequest.STATUS_PROCESSING) >= 1);
        assertTrue(summary.get(WarrantyRequest.STATUS_RECEIVED) >= 1);

        // Lọc theo loại WARRANTY + trạng thái PROCESSING -> thấy phiếu mẫu #1 (Lenovo LOQ 15IRH8)
        long warrantyCount = warrantyDAO.countFiltered(null, WarrantyRequest.STATUS_PROCESSING, WarrantyRequest.TYPE_WARRANTY);
        assertTrue(warrantyCount >= 1);
        List<WarrantyRequest> warrantyList = warrantyDAO.findFiltered(
                null, WarrantyRequest.STATUS_PROCESSING, WarrantyRequest.TYPE_WARRANTY, 1, 10);
        assertTrue(warrantyList.stream().anyMatch(w -> w.getRequestId() == 1
                && "Lenovo LOQ 15IRH8".equals(w.getProductName())
                && "Nguyễn Văn An".equals(w.getCustomerName())
                && "Lê Kỹ Thuật".equals(w.getTechStaffName())));

        // Lọc theo từ khóa mô tả lỗi ("double click") + loại RETURN -> thấy phiếu mẫu #2
        List<WarrantyRequest> returnByKw = warrantyDAO.findFiltered("double click", null, WarrantyRequest.TYPE_RETURN, 1, 10);
        assertTrue(returnByKw.stream().anyMatch(w -> w.getRequestId() == 2
                && "Chuột Logitech G102".equals(w.getProductName())
                && w.getTechStaffName() == null));

        // Lọc theo mã phiếu "#1"
        List<WarrantyRequest> byIdKw = warrantyDAO.findFiltered("#1", null, null, 1, 10);
        assertEquals(1, byIdKw.size());
        assertEquals(1, byIdKw.get(0).getRequestId());

        // Chống tràn offset bằng long
        assertTrue(warrantyDAO.findFiltered(null, null, null, Integer.MAX_VALUE, 10).isEmpty());

        // findById nạp đầy đủ thông tin khách hàng, đơn hàng gốc, sản phẩm, specs, đơn giá, SL, KTV
        WarrantyRequest detail1 = warrantyDAO.findById(1);
        assertNotNull(detail1);
        assertEquals(1, detail1.getRequestId());
        assertEquals(3, detail1.getOrderDetailId());
        assertEquals(2, detail1.getOrderId());
        assertEquals("COMPLETED", detail1.getOrderStatus());
        assertEquals("Lenovo LOQ 15IRH8", detail1.getProductName());
        assertNotNull(detail1.getProductSpecs());
        assertEquals(1, detail1.getQuantity());
        assertEquals(0, new BigDecimal("25890000").compareTo(detail1.getUnitPrice()));
        assertEquals("Nguyễn Văn An", detail1.getCustomerName());
        assertEquals("0911000001", detail1.getCustomerPhone());
        assertEquals("Lê Kỹ Thuật", detail1.getTechStaffName());

        assertNull(warrantyDAO.findById(0));
        assertNull(warrantyDAO.findById(999999));
    }

    @Test
    void updateStatus_mayTrangThaiGanTechStaffId_chanChuyenNguocNhayCocVaPhieuKetThuc() {
        long countBefore = countAllRequests();
        int tempId1 = -1;
        int tempId2 = -1;

        try {
            // 1. Tạo phiếu tạm #1 ở trạng thái RECEIVED (order_detail_id = 1, user_id = 5, tech_staff_id = NULL)
            tempId1 = insertTempRequest(1, 5, WarrantyRequest.TYPE_WARRANTY, "Test DAO state machine #1");
            assertTrue(tempId1 > 0);
            int id1 = tempId1;

            // Chặn nhảy cóc RECEIVED -> DONE hoặc RECEIVED -> RETURNED
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_DONE, 4));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_RETURNED, 4));

            // RECEIVED -> PROCESSING bởi kythuat01 (user_id = 4)
            assertTrue(warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_PROCESSING, 4));
            WarrantyRequest afterProc = warrantyDAO.findById(id1);
            assertEquals(WarrantyRequest.STATUS_PROCESSING, afterProc.getStatus());
            assertEquals(4, afterProc.getTechStaffId());
            assertEquals("Lê Kỹ Thuật", afterProc.getTechStaffName());

            // Chặn chuyển ngược PROCESSING -> RECEIVED
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_RECEIVED, 4));

            // PROCESSING -> DONE
            assertTrue(warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_DONE, 4));
            assertEquals(WarrantyRequest.STATUS_DONE, warrantyDAO.findById(id1).getStatus());

            // Chặn chuyển ngược DONE -> PROCESSING và chặn DONE -> REJECTED
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_PROCESSING, 4));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_REJECTED, 4));

            // DONE -> RETURNED (trạng thái kết thúc)
            assertTrue(warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_RETURNED, 4));
            WarrantyRequest afterReturn = warrantyDAO.findById(id1);
            assertEquals(WarrantyRequest.STATUS_RETURNED, afterReturn.getStatus());
            assertTrue(afterReturn.isTerminalStatus());
            assertEquals(4, afterReturn.getTechStaffId());

            // Chặn mọi thao tác sửa phiếu đã kết thúc RETURNED
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_PROCESSING, 1));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_REJECTED, 1));

            // 2. Tạo phiếu tạm #2 test nhánh từ chối (RECEIVED -> REJECTED) và khóa trạng thái kết thúc
            tempId2 = insertTempRequest(2, 5, WarrantyRequest.TYPE_RETURN, "Test DAO reject #2");
            int id2 = tempId2;
            assertTrue(warrantyDAO.updateStatus(id2, WarrantyRequest.STATUS_REJECTED, 1));
            WarrantyRequest afterReject = warrantyDAO.findById(id2);
            assertEquals(WarrantyRequest.STATUS_REJECTED, afterReject.getStatus());
            assertEquals(1, afterReject.getTechStaffId());
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id2, WarrantyRequest.STATUS_PROCESSING, 4));

            // 3. Tham số không hợp lệ -> ném WarrantyBusinessException
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(0, WarrantyRequest.STATUS_PROCESSING, 4));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(999999, WarrantyRequest.STATUS_PROCESSING, 4));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, "INVALID_STATUS", 4));
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(id1, WarrantyRequest.STATUS_PROCESSING, 0));
        } finally {
            deleteTempRequest(tempId1);
            deleteTempRequest(tempId2);
        }

        assertEquals(countBefore, countAllRequests(), "Số bản ghi WarrantyRequests phải trở về y hệt ban đầu");
    }

    @Test
    void createRequestVaPhanQuyen3CapVaEscalate_chongIdorChongTrungVaKhongDoiTonKho() {
        long countBefore = countAllRequests();
        int createdId = -1;
        try {
            // 1. Chặn IDOR: khach01 (user 5) không thể tạo phiếu lên đơn #3 của khach02 (user 6)
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.createRequest(5, 3, 10, WarrantyRequest.TYPE_WARRANTY, "Thử IDOR"));

            // 2. Chặn đơn chưa COMPLETED: đơn #5 của khach01 đang PENDING
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.createRequest(5, 5, 6, WarrantyRequest.TYPE_WARRANTY, "Đơn chưa hoàn thành"));

            // 3. Chặn requestType ngoài whitelist
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.createRequest(5, 2, 8, "INVALID_TYPE", "Loại sai"));

            // 4. Tạo phiếu RETURN_BASIC thành công cho đơn COMPLETED #2, sản phẩm #8 (SSD Samsung 980) của khach01
            createdId = warrantyDAO.createRequest(5, 2, 8, WarrantyRequest.TYPE_RETURN_BASIC, "Sản phẩm bị lỗi cổng kết nối");
            assertTrue(createdId > 0);
            int reqId = createdId;

            // 5. Chặn tạo trùng phiếu đang mở cho cùng đơn #2 + sản phẩm #8
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.createRequest(5, 2, 8, WarrantyRequest.TYPE_WARRANTY, "Tạo trùng phiếu"));

            // 6. TECHNICAL (chỉ WARRANTY) bị chặn khi cố sửa phiếu RETURN_BASIC
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(reqId, WarrantyRequest.STATUS_PROCESSING, 4,
                            "KT thử sửa", java.util.Set.of(WarrantyRequest.TYPE_WARRANTY)));

            // 7. SALES (RETURN_BASIC) tiếp nhận PROCESSING kèm ghi chú thành công
            assertTrue(warrantyDAO.updateStatus(reqId, WarrantyRequest.STATUS_PROCESSING, 2,
                    "Sales đã tiếp nhận đổi trả", java.util.Set.of(WarrantyRequest.TYPE_RETURN_BASIC)));
            WarrantyRequest afterSales = warrantyDAO.findById(reqId);
            assertEquals(WarrantyRequest.STATUS_PROCESSING, afterSales.getStatus());
            assertEquals("Sales đã tiếp nhận đổi trả", afterSales.getResolutionNote());

            // 8. SALES escalate phiếu RETURN_BASIC sang RETURN_COMPLEX cho ADMIN
            assertTrue(warrantyDAO.escalateToAdmin(reqId, 2, "Khách khiếu nại yêu cầu hoàn tiền đặc biệt"));
            WarrantyRequest afterEscalate = warrantyDAO.findById(reqId);
            assertEquals(WarrantyRequest.TYPE_RETURN_COMPLEX, afterEscalate.getRequestType());

            // 9. Sau khi đã là RETURN_COMPLEX, SALES bị chặn không được xử lý nữa
            assertThrows(WarrantyDAO.WarrantyBusinessException.class,
                    () -> warrantyDAO.updateStatus(reqId, WarrantyRequest.STATUS_RETURNED, 2,
                            "Sales thử đóng", java.util.Set.of(WarrantyRequest.TYPE_RETURN_BASIC)));

            // 10. ADMIN xử lý trực tiếp RETURN_COMPLEX sang RETURNED kèm resolutionNote
            assertTrue(warrantyDAO.updateStatus(reqId, WarrantyRequest.STATUS_RETURNED, 1,
                    "Admin đã duyệt đổi mới và chuyển Kho đối soát", WarrantyDAO.VALID_REQUEST_TYPES));
            WarrantyRequest afterAdmin = warrantyDAO.findById(reqId);
            assertEquals(WarrantyRequest.STATUS_RETURNED, afterAdmin.getStatus());
            assertEquals("Admin đã duyệt đổi mới và chuyển Kho đối soát", afterAdmin.getResolutionNote());
        } finally {
            deleteTempRequest(createdId);
        }

        assertEquals(countBefore, countAllRequests(), "Số bản ghi WarrantyRequests phải trở về y hệt ban đầu");
    }

    private int insertTempRequest(int orderDetailId, int userId, String type, String description) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            WarrantyRequest wr = new WarrantyRequest();
            wr.setOrderDetailId(orderDetailId);
            wr.setUserId(userId);
            wr.setTechStaffId(null);
            wr.setRequestType(type);
            wr.setIssueDescription(description);
            wr.setStatus(WarrantyRequest.STATUS_RECEIVED);
            wr.setCreatedDate(LocalDateTime.now().withNano(0));
            em.persist(wr);
            tx.commit();
            return wr.getRequestId();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private void deleteTempRequest(int requestId) {
        if (requestId <= 0) {
            return;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery("DELETE FROM WarrantyRequest w WHERE w.requestId = :id")
                    .setParameter("id", requestId)
                    .executeUpdate();
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private long countAllRequests() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery("SELECT COUNT(w) FROM WarrantyRequest w", Long.class).getSingleResult();
            return cnt != null ? cnt : 0L;
        } finally {
            em.close();
        }
    }
}
