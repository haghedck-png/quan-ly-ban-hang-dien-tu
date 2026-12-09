package com.coretech.dao;

import com.coretech.entity.Product;
import com.coretech.entity.StockReceipt;
import com.coretech.entity.Supplier;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp WarehouseDAO trực tiếp trên QLBHDTnew (dọn sạch phiếu nhập tạm & khôi phục tồn kho gốc trong finally)
class WarehouseDAOTest {

    private final WarehouseDAO warehouseDAO = new WarehouseDAO();
    private final ProductDAO productDAO = new ProductDAO();

    @Test
    void locTonKhoThongKeNhaCungCapVaLichSuPhieuNhap_khopDuLieuMau() {
        Map<String, Long> stats = warehouseDAO.getInventoryStats();
        assertTrue(stats.get("totalProducts") >= 12);
        assertTrue(stats.get("outOfStockCount") >= 2, "Phải có ít nhất ID 5 và ID 12 tồn = 0");
        assertTrue(stats.get("lowStockCount") >= 1, "Phải có ít nhất ID 4 (tồn = 5)");
        assertTrue(stats.get("totalUnits") > 0);

        // Lọc out_of_stock thấy đúng ID 5 (MSI Katana 15)
        List<Product> outList = warehouseDAO.findInventoryFiltered(null, null, "out_of_stock", 1, 10);
        assertTrue(outList.stream().anyMatch(p -> p.getProductId() == 5 && p.getStockQuantity() == 0));

        // Chống tràn offset
        assertTrue(warehouseDAO.findInventoryFiltered(null, null, "all", Integer.MAX_VALUE, 10).isEmpty());

        // Đọc danh sách nhà cung cấp & phiếu nhập kho mẫu (3 nhà cung cấp, 3 phiếu nhập)
        List<Supplier> suppliers = warehouseDAO.findAllSuppliers();
        assertTrue(suppliers.size() >= 3);

        List<StockReceipt> receipts = warehouseDAO.findRecentReceipts(10);
        assertTrue(receipts.size() >= 3);
        assertNotNull(receipts.get(0).getSupplierName());
        assertNotNull(receipts.get(0).getStaffName());
        assertNotNull(receipts.get(0).getProductSummary());
    }

    @Test
    void nhapKhoGhiPhieuVaGiamKhoNguyenTu_chanAmKhoVaDonSachDuLieuTam() {
        Product p5Before = productDAO.findById(5);
        assertNotNull(p5Before);
        int origStock5 = p5Before.getStockQuantity();
        long receiptsBefore = countReceipts();
        int createdReceiptId = -1;

        try {
            // 1. Nhập thêm +5 cho sản phẩm ID 5 (MSI Katana 15) bởi nhân viên kho kho01 (user_id = 3)
            createdReceiptId = warehouseDAO.restockProduct(5, 5, 3, 1, new BigDecimal("30000000"));
            assertTrue(createdReceiptId > 0);
            assertEquals(origStock5 + 5, productDAO.findById(5).getStockQuantity());
            assertEquals(receiptsBefore + 1, countReceipts());

            // Xác nhận phiếu mới nằm đầu danh sách lịch sử phiếu nhập
            List<StockReceipt> recent = warehouseDAO.findRecentReceipts(5);
            int finalReceiptId = createdReceiptId;
            StockReceipt createdSr = recent.stream()
                    .filter(r -> r.getReceiptId() == finalReceiptId)
                    .findFirst()
                    .orElse(null);
            assertNotNull(createdSr);
            assertEquals(StockReceipt.STATUS_RECEIVED, createdSr.getStatus());
            assertEquals("Trần Văn Kho", createdSr.getStaffName());
            assertTrue(createdSr.getProductSummary().contains("MSI Katana 15 (x5)"));

            // 2. Giảm vượt tồn kho hiện tại -> bị chặn, tồn kho không bị âm
            int stockNow = productDAO.findById(5).getStockQuantity();
            assertThrows(WarehouseDAO.WarehouseBusinessException.class,
                    () -> warehouseDAO.adjustStockDown(5, stockNow + 10));
            assertEquals(stockNow, productDAO.findById(5).getStockQuantity());

            // 3. Giảm hợp lệ -5 -> tồn kho quay về chính xác origStock5
            assertTrue(warehouseDAO.adjustStockDown(5, 5));
            assertEquals(origStock5, productDAO.findById(5).getStockQuantity());

            // 4. Số lượng <= 0 hoặc > 10000 -> ném lỗi nghiệp vụ
            assertThrows(WarehouseDAO.WarehouseBusinessException.class,
                    () -> warehouseDAO.restockProduct(5, 0, 3, 1, null));
            assertThrows(WarehouseDAO.WarehouseBusinessException.class,
                    () -> warehouseDAO.adjustStockDown(5, 10001));
        } finally {
            cleanupTempReceipt(createdReceiptId);
            restoreStock(5, origStock5);
        }

        assertEquals(receiptsBefore, countReceipts());
        assertEquals(origStock5, productDAO.findById(5).getStockQuantity());
    }

    private long countReceipts() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object count = em.createNativeQuery("SELECT COUNT(*) FROM StockReceipts").getSingleResult();
            return (count instanceof Number) ? ((Number) count).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    private void cleanupTempReceipt(int receiptId) {
        if (receiptId <= 0) {
            return;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createNativeQuery("DELETE FROM StockReceiptDetails WHERE receipt_id = :id")
                    .setParameter("id", receiptId)
                    .executeUpdate();
            em.createNativeQuery("DELETE FROM StockReceipts WHERE receipt_id = :id")
                    .setParameter("id", receiptId)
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
}
