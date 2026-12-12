package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.Product;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp OrderDAO trực tiếp trên QLBHDTnew (mọi dữ liệu tạm được dọn sạch & khôi phục tồn kho trong finally)
class OrderDAOTest {

    private final OrderDAO orderDAO = new OrderDAO();
    private final ProductDAO productDAO = new ProductDAO();

    @Test
    void docDonHangMauVaChongIDOR_traVeDungDuLieuVaChanXemDonNguoiKhac() {
        // khach01 (user_id = 5) có ít nhất 3 đơn mẫu: 5 (PENDING), 2 (COMPLETED, WELCOME10), 1 (COMPLETED)
        List<Order> khach01Orders = orderDAO.findByUserId(5);
        assertTrue(khach01Orders.size() >= 3);
        for (int i = 1; i < khach01Orders.size(); i++) {
            assertTrue(khach01Orders.get(i - 1).getOrderId() > khach01Orders.get(i).getOrderId(),
                    "Phải sắp xếp order_id giảm dần (mới nhất trước)");
        }
        assertTrue(khach01Orders.stream().anyMatch(o -> o.getOrderId() == 5));
        assertTrue(khach01Orders.stream().anyMatch(o -> o.getOrderId() == 1));

        Order seedOrder2 = khach01Orders.stream()
                .filter(o -> o.getOrderId() == 2)
                .findFirst()
                .orElse(null);
        assertNotNull(seedOrder2);
        assertEquals(1, seedOrder2.getPromoId());
        assertEquals("WELCOME10", seedOrder2.getPromoCode());
        assertEquals(0, new BigDecimal("27090000").compareTo(seedOrder2.getTotalAmount()));

        // Đúng chủ đơn #1 (khach01 = 5): trả đầy đủ chi tiết & productName, categoryName
        Order detailOrder1 = orderDAO.findByIdAndUserId(1, 5);
        assertNotNull(detailOrder1);
        assertEquals(1, detailOrder1.getOrderId());
        assertEquals(5, detailOrder1.getCustomerId());
        assertEquals(Order.STATUS_COMPLETED, detailOrder1.getStatus());
        assertEquals(0, new BigDecimal("22800000").compareTo(detailOrder1.getTotalAmount()));
        assertEquals(3, detailOrder1.getTotalQuantity());
        assertEquals(2, detailOrder1.getItems().size());
        assertEquals("iPhone 15 128GB", detailOrder1.getItems().get(0).getProductName());
        assertEquals("Chuột Logitech G102", detailOrder1.getItems().get(1).getProductName());
        assertNotNull(detailOrder1.getItems().get(0).getCategoryName());

        // Chống IDOR: khach02 (user_id = 6) không đọc được đơn #1 của khach01 và ngược lại
        assertNull(orderDAO.findByIdAndUserId(1, 6), "Không được phép đọc đơn hàng của người dùng khác");
        assertNull(orderDAO.findByIdAndUserId(4, 5), "Không được phép đọc đơn hàng của người dùng khác");
        assertNull(orderDAO.findByIdAndUserId(999999, 5));
    }

    @Test
    void placeOrderDuoi50Trieu_taoDonPendingPromoNullVaTruTonKhoChinhXac() {
        Product p9Before = productDAO.findById(9);
        Product p10Before = productDAO.findById(10);
        assertNotNull(p9Before);
        assertNotNull(p10Before);
        int origStock9 = p9Before.getStockQuantity();
        int origStock10 = p10Before.getStockQuantity();

        int createdOrderId = -1;
        try {
            Map<Integer, Integer> cart = new LinkedHashMap<>();
            cart.put(10, 1); // 1.500.000
            cart.put(9, 2);  // 2 x 400.000 = 800.000 -> Tổng = 2.300.000 (< 50 triệu)

            createdOrderId = orderDAO.placeOrder(5, "  123 Nguyễn Trãi, Quận 5, TP.HCM  ", cart);
            assertTrue(createdOrderId > 0);

            Order saved = orderDAO.findByIdAndUserId(createdOrderId, 5);
            assertNotNull(saved);
            assertEquals(Order.STATUS_PENDING, saved.getStatus());
            assertEquals(Order.CHANNEL_ONLINE, saved.getOrderChannel());
            assertNull(saved.getPromoId());
            assertNull(saved.getStaffId());
            assertEquals("123 Nguyễn Trãi, Quận 5, TP.HCM", saved.getShippingAddress());
            assertEquals(0, new BigDecimal("2300000").compareTo(saved.getTotalAmount()));
            assertEquals(3, saved.getTotalQuantity());
            assertEquals(2, saved.getItems().size());

            // Kiểm tra giá lưu trong OrderDetails khớp giá thật từ Products
            OrderDetail item9 = saved.getItems().stream().filter(d -> d.getProductId() == 9).findFirst().orElse(null);
            OrderDetail item10 = saved.getItems().stream().filter(d -> d.getProductId() == 10).findFirst().orElse(null);
            assertNotNull(item9);
            assertNotNull(item10);
            assertEquals(0, p9Before.getPrice().compareTo(item9.getUnitPrice()));
            assertEquals(0, p10Before.getPrice().compareTo(item10.getUnitPrice()));
            assertEquals(p9Before.getProductName(), item9.getProductName());

            // Kiểm tra tồn kho đã bị trừ đúng số lượng
            assertEquals(origStock9 - 2, productDAO.findById(9).getStockQuantity());
            assertEquals(origStock10 - 1, productDAO.findById(10).getStockQuantity());
        } finally {
            cleanupTempOrder(createdOrderId);
            restoreStock(9, origStock9);
            restoreStock(10, origStock10);
        }
    }

    @Test
    void placeOrderTu50TrieuTroLen_tuDongGanTrangThaiPendingApproval() {
        Product p1Before = productDAO.findById(1);
        assertNotNull(p1Before);
        int origStock1 = p1Before.getStockQuantity();

        int createdOrderId = -1;
        try {
            // 3 x 22.000.000 = 66.000.000 (>= 50.000.000)
            Map<Integer, Integer> cart = Collections.singletonMap(1, 3);
            createdOrderId = orderDAO.placeOrder(5, "88 Đồng Khởi, Quận 1, TP.HCM", cart);
            assertTrue(createdOrderId > 0);

            Order saved = orderDAO.findByIdAndUserId(createdOrderId, 5);
            assertNotNull(saved);
            assertEquals(Order.STATUS_PENDING_APPROVAL, saved.getStatus());
            assertNull(saved.getPromoId());
            assertEquals(0, new BigDecimal("66000000").compareTo(saved.getTotalAmount()));
            assertEquals(origStock1 - 3, productDAO.findById(1).getStockQuantity());
        } finally {
            cleanupTempOrder(createdOrderId);
            restoreStock(1, origStock1);
        }
    }

    @Test
    void cancelOrderByCustomer_hoanTonKhoChinhXacVaChongHuyDupChongIDOR() {
        Product p9Before = productDAO.findById(9);
        Product p10Before = productDAO.findById(10);
        assertNotNull(p9Before);
        assertNotNull(p10Before);
        int origStock9 = p9Before.getStockQuantity();
        int origStock10 = p10Before.getStockQuantity();

        int createdOrderId = -1;
        try {
            Map<Integer, Integer> cart = new LinkedHashMap<>();
            cart.put(9, 2);
            cart.put(10, 1);

            createdOrderId = orderDAO.placeOrder(5, "99 Hai Bà Trưng, Quận 1, TP.HCM", cart);
            assertEquals(origStock9 - 2, productDAO.findById(9).getStockQuantity());
            assertEquals(origStock10 - 1, productDAO.findById(10).getStockQuantity());

            // Người khác (khach02 = 6) thử hủy đơn của khach01 -> bị chặn, không hoàn kho
            assertFalse(orderDAO.cancelOrderByCustomer(createdOrderId, 6));
            assertEquals(Order.STATUS_PENDING, orderDAO.findByIdAndUserId(createdOrderId, 5).getStatus());
            assertEquals(origStock9 - 2, productDAO.findById(9).getStockQuantity());

            // Chính chủ hủy lần 1 -> thành công, đổi sang CANCELLED và hoàn nguyên tồn kho
            assertTrue(orderDAO.cancelOrderByCustomer(createdOrderId, 5));
            Order cancelled = orderDAO.findByIdAndUserId(createdOrderId, 5);
            assertNotNull(cancelled);
            assertEquals(Order.STATUS_CANCELLED, cancelled.getStatus());
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity());
            assertEquals(origStock10, productDAO.findById(10).getStockQuantity());

            // Gọi hủy lần 2 -> bị chặn, tuyệt đối không cộng tồn kho đúp
            assertFalse(orderDAO.cancelOrderByCustomer(createdOrderId, 5));
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity());
            assertEquals(origStock10, productDAO.findById(10).getStockQuantity());

            // Không được hủy đơn mẫu đã COMPLETED (đơn #1 của khach01)
            assertFalse(orderDAO.cancelOrderByCustomer(1, 5));
        } finally {
            cleanupTempOrder(createdOrderId);
            restoreStock(9, origStock9);
            restoreStock(10, origStock10);
        }
    }

    @Test
    void placeOrderThieuHangHoacNgungBan_rollbackNguyenTuKhongTaoDonVaKhongTruKho() {
        Product p9Before = productDAO.findById(9);
        assertNotNull(p9Before);
        int origStock9 = p9Before.getStockQuantity();
        long orderCountBefore = countAllOrders();

        try {
            // 1. Đặt sản phẩm còn hàng (ID 9) chung với sản phẩm hết hàng (ID 5, stock = 0) -> rollback cả hai
            Map<Integer, Integer> cartWithOutOfStock = new LinkedHashMap<>();
            cartWithOutOfStock.put(9, 2);
            cartWithOutOfStock.put(5, 1);
            OrderDAO.OrderBusinessException exOutOfStock = assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "10 Lê Duẩn, Quận 1, TP.HCM", cartWithOutOfStock)
            );
            assertTrue(exOutOfStock.getMessage().contains("MSI Katana 15"));
            assertEquals(orderCountBefore, countAllOrders(), "Không được tạo bản ghi Orders khi rollback");
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity(), "Tồn kho sản phẩm còn hàng phải được rollback");

            // 2. Đặt sản phẩm còn hàng (ID 9) chung với sản phẩm ngừng bán (ID 12, is_available = 0) -> rollback cả hai
            Map<Integer, Integer> cartWithUnavailable = new LinkedHashMap<>();
            cartWithUnavailable.put(9, 2);
            cartWithUnavailable.put(12, 1);
            OrderDAO.OrderBusinessException exUnavailable = assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "10 Lê Duẩn, Quận 1, TP.HCM", cartWithUnavailable)
            );
            assertTrue(exUnavailable.getMessage().contains("Xiaomi Band 8"));
            assertEquals(orderCountBefore, countAllOrders());
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity());

            // 3. Đặt vượt quá số lượng tồn kho hiện có của sản phẩm ID 9
            Map<Integer, Integer> cartExceedStock = Collections.singletonMap(9, origStock9 + 5);
            assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "10 Lê Duẩn, Quận 1, TP.HCM", cartExceedStock)
            );
            assertEquals(orderCountBefore, countAllOrders());
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity());

            // 4. Giỏ hàng rỗng hoặc địa chỉ rỗng -> lỗi nghiệp vụ rõ ràng
            assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "10 Lê Duẩn", Collections.emptyMap())
            );
            assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "   ", Collections.singletonMap(9, 1))
            );
        } finally {
            restoreStock(9, origStock9);
        }
    }

    @Test
    void staffFindAllFilteredVaCountByStatusVaFindByIdForStaff_khopDuLieuMau() {
        Map<String, Long> counts = orderDAO.countByStatus();
        assertTrue(counts.get("ALL") >= 6);
        assertTrue(counts.get(Order.STATUS_PENDING_APPROVAL) >= 1);
        assertTrue(counts.get(Order.STATUS_COMPLETED) >= 3);

        // Tìm đơn lớn mẫu #6 bằng "#6" + status PENDING_APPROVAL
        long matched = orderDAO.countAllFiltered("#6", Order.STATUS_PENDING_APPROVAL);
        assertEquals(1, matched);
        List<Order> found = orderDAO.findAllFiltered("#6", Order.STATUS_PENDING_APPROVAL, 1, 10);
        assertEquals(1, found.size());
        assertEquals(6, found.get(0).getOrderId());
        assertEquals("khach02", found.get(0).getCustomerUsername());
        assertNotNull(found.get(0).getCustomerName());

        // Đọc chi tiết đơn #2 cho staff -> đủ thông tin khách, nhân viên, promo WELCOME10 và items
        Order detail2 = orderDAO.findByIdForStaff(2);
        assertNotNull(detail2);
        assertEquals("WELCOME10", detail2.getPromoCode());
        assertEquals("khach01", detail2.getCustomerUsername());
        assertNotNull(detail2.getStaffName());
        assertEquals(2, detail2.getItems().size());
        assertNotNull(detail2.getItems().get(0).getProductName());

        // Chống tràn offset
        assertTrue(orderDAO.findAllFiltered(null, null, Integer.MAX_VALUE, 10).isEmpty());
    }

    @Test
    void updateOrderStatus_mayTrangThaiDuyetDonLonVaHuyHoanKhoNguyenTu() {
        Product p1Before = productDAO.findById(1);
        Product p9Before = productDAO.findById(9);
        assertNotNull(p1Before);
        assertNotNull(p9Before);
        int origStock1 = p1Before.getStockQuantity();
        int origStock9 = p9Before.getStockQuantity();

        int bigOrderId = -1;
        int normalOrderId = -1;
        try {
            // 1. Đơn lớn >= 50tr (3 x iPhone 15 = 66tr -> PENDING_APPROVAL)
            bigOrderId = orderDAO.placeOrder(5, "100 Nguyễn Huệ, TP.HCM", Collections.singletonMap(1, 3));
            assertEquals(Order.STATUS_PENDING_APPROVAL, orderDAO.findByIdForStaff(bigOrderId).getStatus());

            // SALES (isAdmin = false) KHÔNG được duyệt hoặc hủy đơn PENDING_APPROVAL
            int finalBigId = bigOrderId;
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBigId, Order.STATUS_CONFIRMED, 2, false));
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBigId, Order.STATUS_CANCELLED, 2, false));
            assertEquals(Order.STATUS_PENDING_APPROVAL, orderDAO.findByIdForStaff(bigOrderId).getStatus());

            // ADMIN duyệt -> CONFIRMED
            assertTrue(orderDAO.updateOrderStatus(bigOrderId, Order.STATUS_CONFIRMED, 1, true));
            assertEquals(Order.STATUS_CONFIRMED, orderDAO.findByIdForStaff(bigOrderId).getStatus());

            // Chặn chuyển ngược CONFIRMED -> PENDING và chặn nhảy cóc CONFIRMED -> COMPLETED
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBigId, Order.STATUS_PENDING, 2, false));
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBigId, Order.STATUS_COMPLETED, 2, false));

            // SALES đẩy tiếp CONFIRMED -> SHIPPING -> COMPLETED
            assertTrue(orderDAO.updateOrderStatus(bigOrderId, Order.STATUS_SHIPPING, 2, false));
            assertEquals(Order.STATUS_SHIPPING, orderDAO.findByIdForStaff(bigOrderId).getStatus());
            assertTrue(orderDAO.updateOrderStatus(bigOrderId, Order.STATUS_COMPLETED, 2, false));
            assertEquals(Order.STATUS_COMPLETED, orderDAO.findByIdForStaff(bigOrderId).getStatus());

            // Chặn sửa/hủy đơn đã COMPLETED
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBigId, Order.STATUS_CANCELLED, 1, true));

            // 2. Đơn thường (2 x Chuột G102 -> PENDING), chuyển CONFIRMED rồi Hủy -> hoàn kho nguyên tử, chống hủy đúp
            normalOrderId = orderDAO.placeOrder(5, "200 Lê Lợi, TP.HCM", Collections.singletonMap(9, 2));
            assertEquals(origStock9 - 2, productDAO.findById(9).getStockQuantity());
            assertTrue(orderDAO.updateOrderStatus(normalOrderId, Order.STATUS_CONFIRMED, 2, false));
            assertTrue(orderDAO.updateOrderStatus(normalOrderId, Order.STATUS_CANCELLED, 2, false));
            assertEquals(Order.STATUS_CANCELLED, orderDAO.findByIdForStaff(normalOrderId).getStatus());
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity(), "Hủy đơn phải hoàn nguyên tồn kho");

            // Gọi hủy lần 2 -> ném ngoại lệ và KHÔNG cộng kho đúp
            int finalNormalId = normalOrderId;
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalNormalId, Order.STATUS_CANCELLED, 1, true));
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity(), "Không được hoàn kho đúp");
        } finally {
            cleanupTempOrder(bigOrderId);
            cleanupTempOrder(normalOrderId);
            restoreStock(1, origStock1);
            restoreStock(9, origStock9);
        }
    }

    private long countAllOrders() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object count = em.createNativeQuery("SELECT COUNT(*) FROM Orders").getSingleResult();
            return (count instanceof Number) ? ((Number) count).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    private void cleanupTempOrder(int orderId) {
        if (orderId <= 0) {
            return;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createNativeQuery("DELETE FROM OrderDetails WHERE order_id = :id")
                    .setParameter("id", orderId)
                    .executeUpdate();
            em.createNativeQuery("DELETE FROM Orders WHERE order_id = :id")
                    .setParameter("id", orderId)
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

    private void restoreStock(int productId, int originalStock) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery("UPDATE Product p SET p.stockQuantity = :stock WHERE p.productId = :id")
                    .setParameter("stock", originalStock)
                    .setParameter("id", productId)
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

    @Test
    void placeOrderCoVoucherHopLeVaHetHan_luuPromoIdTinhDungGiamGiaVaRollbackKhiLoi() {
        Product p9Before = productDAO.findById(9);
        assertNotNull(p9Before);
        int origStock9 = p9Before.getStockQuantity();
        int createdOrderId = -1;
        int zeroFloorOrderId = -1;

        try {
            // 1. Mã không tồn tại & mã đã hết hạn (TET2026) -> ném OrderBusinessException và KHÔNG trừ tồn kho
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), "MA_KHONG_TON_TAI"));
            assertThrows(OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), "TET2026"));
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity(),
                    "Rollback khi mã voucher sai/hết hạn không được trừ tồn kho");

            // 2. Mã WELCOME10 (10%) trên 2 x 400.000 = 800.000 -> giảm 80.000, tổng cuối = 720.000
            createdOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 2), "welcome10");
            assertTrue(createdOrderId > 0);
            Order saved = orderDAO.findByIdAndUserId(createdOrderId, 5);
            assertNotNull(saved);
            assertEquals(1, saved.getPromoId());
            assertEquals("WELCOME10", saved.getPromoCode());
            assertEquals(0, new BigDecimal("800000").compareTo(saved.getTotalAmount()));
            assertEquals(0, new BigDecimal("80000").compareTo(saved.getDiscountAmount()));
            assertEquals(0, new BigDecimal("720000").compareTo(saved.getFinalAmount()));
            assertEquals(origStock9 - 2, productDAO.findById(9).getStockQuantity());

            // 3. Mã GIAM500K (500.000 đ) trên 1 x 400.000 = 400.000 -> giảm tối đa 400.000, tổng cuối = 0 (không âm)
            zeroFloorOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), "GIAM500K");
            assertTrue(zeroFloorOrderId > 0);
            Order zeroOrder = orderDAO.findByIdAndUserId(zeroFloorOrderId, 5);
            assertNotNull(zeroOrder);
            assertEquals(2, zeroOrder.getPromoId());
            assertEquals("GIAM500K", zeroOrder.getPromoCode());
            assertEquals(0, new BigDecimal("400000").compareTo(zeroOrder.getDiscountAmount()));
            assertEquals(0, BigDecimal.ZERO.compareTo(zeroOrder.getFinalAmount()));
        } finally {
            cleanupTempOrder(createdOrderId);
            cleanupTempOrder(zeroFloorOrderId);
            restoreStock(9, origStock9);
        }
    }

    @Test
    void paymentMethodVaConfirmPaymentVaRangBuocCheoHoanThanhVaChanKhachHuyDonPaid() {
        Product p9Before = productDAO.findById(9);
        assertNotNull(p9Before);
        int origStock9 = p9Before.getStockQuantity();
        long countBefore = countAllOrders();

        int codOrderId = -1;
        int bankOrderId = -1;
        int cancelledOrderId = -1;
        int paidCustomerOrderId = -1;

        try {
            // 1. Từ chối payment_method ngoài whitelist (CRYPTO / FREE) -> rollback, không tạo đơn, không trừ kho
            for (String badMethod : List.of("CRYPTO", "FREE", "VNPAY")) {
                assertThrows(OrderDAO.OrderBusinessException.class,
                        () -> orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), null, badMethod));
            }
            assertEquals(countBefore, countAllOrders());
            assertEquals(origStock9, productDAO.findById(9).getStockQuantity());

            // 2. Đặt đơn COD -> mặc định UNPAID; đẩy CONFIRMED -> SHIPPING -> COMPLETED tự động chuyển PAID
            codOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), null, Order.PAYMENT_METHOD_COD);
            Order codOrder = orderDAO.findByIdForStaff(codOrderId);
            assertNotNull(codOrder);
            assertEquals(Order.PAYMENT_METHOD_COD, codOrder.getPaymentMethod());
            assertEquals(Order.PAYMENT_STATUS_UNPAID, codOrder.getPaymentStatus());

            assertTrue(orderDAO.updateOrderStatus(codOrderId, Order.STATUS_CONFIRMED, 2, false));
            assertTrue(orderDAO.updateOrderStatus(codOrderId, Order.STATUS_SHIPPING, 2, false));
            assertEquals(Order.PAYMENT_STATUS_UNPAID, orderDAO.findByIdForStaff(codOrderId).getPaymentStatus());
            assertTrue(orderDAO.updateOrderStatus(codOrderId, Order.STATUS_COMPLETED, 2, false));
            Order codCompleted = orderDAO.findByIdForStaff(codOrderId);
            assertEquals(Order.STATUS_COMPLETED, codCompleted.getStatus());
            assertEquals(Order.PAYMENT_STATUS_PAID, codCompleted.getPaymentStatus(),
                    "Đơn COD khi hoàn thành phải tự động chuyển sang PAID");

            // 3. Đặt đơn BANK_TRANSFER -> luôn ép UNPAID; chuyển SHIPPING -> COMPLETED khi UNPAID phải bị chặn
            bankOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), null, Order.PAYMENT_METHOD_BANK_TRANSFER);
            Order bankOrder = orderDAO.findByIdAndUserId(bankOrderId, 5);
            assertNotNull(bankOrder);
            assertEquals(Order.PAYMENT_METHOD_BANK_TRANSFER, bankOrder.getPaymentMethod());
            assertEquals(Order.PAYMENT_STATUS_UNPAID, bankOrder.getPaymentStatus());

            // Lọc nhân viên theo paymentMethod & paymentStatus tìm thấy đúng đơn BANK_TRANSFER + UNPAID
            assertTrue(orderDAO.countAllFiltered("#" + bankOrderId, null, Order.PAYMENT_METHOD_BANK_TRANSFER, Order.PAYMENT_STATUS_UNPAID) == 1L);

            assertTrue(orderDAO.updateOrderStatus(bankOrderId, Order.STATUS_CONFIRMED, 2, false));
            assertTrue(orderDAO.updateOrderStatus(bankOrderId, Order.STATUS_SHIPPING, 2, false));

            int finalBankId = bankOrderId;
            OrderDAO.OrderBusinessException exUnpaidComplete = assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.updateOrderStatus(finalBankId, Order.STATUS_COMPLETED, 2, false));
            assertTrue(exUnpaidComplete.getMessage().contains("chưa được xác nhận thanh toán"));
            assertEquals(Order.STATUS_SHIPPING, orderDAO.findByIdForStaff(bankOrderId).getStatus());

            // Xác nhận thanh toán -> PAID, gọi lại lần 2 bị chặn; sau đó COMPLETED thành công
            assertTrue(orderDAO.confirmPayment(bankOrderId, 2));
            assertEquals(Order.PAYMENT_STATUS_PAID, orderDAO.findByIdForStaff(bankOrderId).getPaymentStatus());
            assertThrows(OrderDAO.OrderBusinessException.class, () -> orderDAO.confirmPayment(finalBankId, 2));
            assertTrue(orderDAO.updateOrderStatus(bankOrderId, Order.STATUS_COMPLETED, 2, false));
            assertEquals(Order.STATUS_COMPLETED, orderDAO.findByIdForStaff(bankOrderId).getStatus());

            // 4. Đơn đã CANCELLED -> chặn confirmPayment
            cancelledOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), null, Order.PAYMENT_METHOD_BANK_TRANSFER);
            assertTrue(orderDAO.updateOrderStatus(cancelledOrderId, Order.STATUS_CANCELLED, 2, false));
            int finalCancelledId = cancelledOrderId;
            assertThrows(OrderDAO.OrderBusinessException.class, () -> orderDAO.confirmPayment(finalCancelledId, 2));

            // 5. Khách hàng tự hủy đơn PENDING đã được xác nhận PAID -> bị chặn và giữ nguyên tồn kho
            paidCustomerOrderId = orderDAO.placeOrder(5, "12 Nguyễn Huệ, TP.HCM", Map.of(9, 1), null, Order.PAYMENT_METHOD_BANK_TRANSFER);
            int stockAfterPlace = productDAO.findById(9).getStockQuantity();
            assertTrue(orderDAO.confirmPayment(paidCustomerOrderId, 2));
            int finalPaidCustomerId = paidCustomerOrderId;
            OrderDAO.OrderBusinessException exPaidCancel = assertThrows(
                    OrderDAO.OrderBusinessException.class,
                    () -> orderDAO.cancelOrderByCustomer(finalPaidCustomerId, 5));
            assertTrue(exPaidCancel.getMessage().contains("hoàn tiền"));
            assertEquals(Order.STATUS_PENDING, orderDAO.findByIdAndUserId(paidCustomerOrderId, 5).getStatus());
            assertEquals(stockAfterPlace, productDAO.findById(9).getStockQuantity());
        } finally {
            cleanupTempOrder(codOrderId);
            cleanupTempOrder(bankOrderId);
            cleanupTempOrder(cancelledOrderId);
            cleanupTempOrder(paidCustomerOrderId);
            restoreStock(9, origStock9);
        }
    }
}
