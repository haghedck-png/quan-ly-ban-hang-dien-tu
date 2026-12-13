package com.coretech.dao;

import com.coretech.entity.Product;
import com.coretech.entity.StockAudit;
import com.coretech.entity.StockReceipt;
import com.coretech.entity.StockReceiptDetail;
import com.coretech.entity.Supplier;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WarehouseDAO {

    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final int MAX_ADJUST_QUANTITY = 10000;
    public static final int MAX_AUDIT_QUANTITY = 1000000;
    public static final int MAX_AUDIT_NOTE_LENGTH = 500;

    private static final String SELECT_INVENTORY_SQL =
            "SELECT p.product_id, p.category_id, p.product_name, p.specs, p.price, "
          + "       p.stock_quantity, p.is_available, c.category_name "
          + "FROM Products p "
          + "LEFT JOIN Categories c ON p.category_id = c.category_id ";

    public static class WarehouseBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public WarehouseBusinessException(String message) {
            super(message);
        }
    }

    public static class ShipmentRecord {
        private int orderId;
        private LocalDateTime createdDate;
        private String customerName;
        private String staffName;
        private String status;
        private String productSummary;
        private int totalQuantity;

        public int getOrderId() {
            return orderId;
        }

        public void setOrderId(int orderId) {
            this.orderId = orderId;
        }

        public LocalDateTime getCreatedDate() {
            return createdDate;
        }

        public void setCreatedDate(LocalDateTime createdDate) {
            this.createdDate = createdDate;
        }

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public String getStaffName() {
            return staffName;
        }

        public void setStaffName(String staffName) {
            this.staffName = staffName;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getProductSummary() {
            return productSummary;
        }

        public void setProductSummary(String productSummary) {
            this.productSummary = productSummary;
        }

        public int getTotalQuantity() {
            return totalQuantity;
        }

        public void setTotalQuantity(int totalQuantity) {
            this.totalQuantity = totalQuantity;
        }
    }

    @SuppressWarnings("unchecked")
    public List<Product> findInventoryFiltered(String keyword, Integer categoryId,
                                               String stockFilter, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String trimmedKw = normalizeKeyword(keyword);
        String sql = SELECT_INVENTORY_SQL
                + buildInventoryWhereClause(trimmedKw, categoryId, stockFilter)
                + " ORDER BY p.stock_quantity ASC, p.product_id ASC "
                + " OFFSET :offset ROWS FETCH NEXT :pageSize ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyInventoryParameters(query, trimmedKw, categoryId);
            query.setParameter("offset", (int) offset);
            query.setParameter("pageSize", safePageSize);

            List<Object[]> rows = query.getResultList();
            List<Product> products = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                products.add(mapProductRow(row));
            }
            return products;
        } finally {
            em.close();
        }
    }

    public long countInventoryFiltered(String keyword, Integer categoryId, String stockFilter) {
        String trimmedKw = normalizeKeyword(keyword);
        String sql = "SELECT COUNT(*) FROM Products p "
                + "LEFT JOIN Categories c ON p.category_id = c.category_id "
                + buildInventoryWhereClause(trimmedKw, categoryId, stockFilter);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyInventoryParameters(query, trimmedKw, categoryId);
            Object result = query.getSingleResult();
            return (result instanceof Number) ? ((Number) result).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    public Map<String, Long> getInventoryStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("totalProducts", 0L);
        stats.put("outOfStockCount", 0L);
        stats.put("lowStockCount", 0L);
        stats.put("inStockCount", 0L);
        stats.put("totalUnits", 0L);

        String sql = "SELECT COUNT(*), "
                + "ISNULL(SUM(CASE WHEN stock_quantity = 0 THEN 1 ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN stock_quantity > 0 AND stock_quantity <= 5 THEN 1 ELSE 0 END), 0), "
                + "ISNULL(SUM(CASE WHEN stock_quantity > 5 THEN 1 ELSE 0 END), 0), "
                + "ISNULL(SUM(CAST(stock_quantity AS BIGINT)), 0) "
                + "FROM Products";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object[] row = (Object[]) em.createNativeQuery(sql).getSingleResult();
            if (row != null) {
                stats.put("totalProducts", toLong(row[0]));
                stats.put("outOfStockCount", toLong(row[1]));
                stats.put("lowStockCount", toLong(row[2]));
                stats.put("inStockCount", toLong(row[3]));
                stats.put("totalUnits", toLong(row[4]));
            }
            return stats;
        } finally {
            em.close();
        }
    }

    @SuppressWarnings("unchecked")
    public List<Product> findLowOrOutOfStock(int limit) {
        int safeLimit = limit > 0 ? Math.min(limit, 50) : 6;
        String sql = SELECT_INVENTORY_SQL
                + "WHERE p.stock_quantity <= :threshold "
                + "ORDER BY p.stock_quantity ASC, p.product_id ASC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("threshold", LOW_STOCK_THRESHOLD)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            List<Product> products = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                products.add(mapProductRow(row));
            }
            return products;
        } finally {
            em.close();
        }
    }

    public List<Supplier> findAllSuppliers() {
        return new SupplierDAO().findAll();
    }

    public int restockProduct(int productId, int quantity, int warehouseStaffId,
                              Integer supplierId, BigDecimal importPrice) {
        if (productId <= 0) {
            throw new WarehouseBusinessException("Mã sản phẩm không hợp lệ.");
        }
        if (quantity < 1 || quantity > MAX_ADJUST_QUANTITY) {
            throw new WarehouseBusinessException(
                    "Số lượng nhập kho phải là số nguyên từ 1 đến " + MAX_ADJUST_QUANTITY + ".");
        }
        if (warehouseStaffId <= 0) {
            throw new WarehouseBusinessException("Tài khoản nhân viên kho không hợp lệ.");
        }
        if (importPrice != null && importPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new WarehouseBusinessException("Giá nhập kho không được âm.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Product product = em.find(Product.class, productId);
            if (product == null) {
                tx.rollback();
                throw new WarehouseBusinessException("Không tìm thấy sản phẩm #" + productId + ".");
            }
            BigDecimal defaultPrice = product.getPrice() != null ? product.getPrice() : BigDecimal.ZERO;
            em.detach(product);

            Integer resolvedSupplierId = resolveSupplierId(em, supplierId);
            if (resolvedSupplierId == null) {
                tx.rollback();
                throw new WarehouseBusinessException("Nhà cung cấp không tồn tại trong hệ thống.");
            }

            BigDecimal effectiveImportPrice = (importPrice != null) ? importPrice : defaultPrice;

            int updatedRows = em.createQuery(
                            "UPDATE Product p SET p.stockQuantity = p.stockQuantity + :qty WHERE p.productId = :id")
                    .setParameter("qty", quantity)
                    .setParameter("id", productId)
                    .executeUpdate();
            if (updatedRows != 1) {
                tx.rollback();
                throw new WarehouseBusinessException("Không thể cập nhật tồn kho cho sản phẩm #" + productId + ".");
            }

            StockReceipt receipt = new StockReceipt();
            receipt.setSupplierId(resolvedSupplierId);
            receipt.setWarehouseStaffId(warehouseStaffId);
            receipt.setReceiptDate(LocalDate.now());
            receipt.setStatus(StockReceipt.STATUS_RECEIVED);
            em.persist(receipt);
            em.flush();

            StockReceiptDetail detail = new StockReceiptDetail();
            detail.setReceiptId(receipt.getReceiptId());
            detail.setProductId(productId);
            detail.setQuantity(quantity);
            detail.setImportPrice(effectiveImportPrice);
            em.persist(detail);

            tx.commit();
            return receipt.getReceiptId();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean adjustStockDown(int productId, int quantity) {
        if (productId <= 0) {
            throw new WarehouseBusinessException("Mã sản phẩm không hợp lệ.");
        }
        if (quantity < 1 || quantity > MAX_ADJUST_QUANTITY) {
            throw new WarehouseBusinessException(
                    "Số lượng giảm kho phải là số nguyên từ 1 đến " + MAX_ADJUST_QUANTITY + ".");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Product product = em.find(Product.class, productId);
            if (product == null) {
                tx.rollback();
                throw new WarehouseBusinessException("Không tìm thấy sản phẩm #" + productId + ".");
            }
            String productName = product.getProductName();
            int currentStock = product.getStockQuantity();
            em.detach(product);

            int updatedRows = em.createQuery(
                            "UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty "
                          + "WHERE p.productId = :id AND p.stockQuantity >= :qty")
                    .setParameter("qty", quantity)
                    .setParameter("id", productId)
                    .executeUpdate();
            if (updatedRows != 1) {
                tx.rollback();
                throw new WarehouseBusinessException(
                        "Không thể giảm " + quantity + " cho sản phẩm \"" + productName
                                + "\" vì tồn kho hiện tại chỉ còn " + currentStock + " (không cho phép âm kho).");
            }

            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public int auditStock(int productId, int actualQuantity, int staffId, String note) {
        if (productId <= 0) {
            throw new WarehouseBusinessException("Mã sản phẩm kiểm kê không hợp lệ.");
        }
        if (staffId <= 0) {
            throw new WarehouseBusinessException("Tài khoản nhân viên kiểm kê không hợp lệ.");
        }
        if (actualQuantity < 0 || actualQuantity > MAX_AUDIT_QUANTITY) {
            throw new WarehouseBusinessException(
                    "Số lượng tồn thực tế phải là số nguyên từ 0 đến " + MAX_AUDIT_QUANTITY + ".");
        }
        String trimmedNote = (note != null) ? note.trim() : "";
        if (trimmedNote.length() > MAX_AUDIT_NOTE_LENGTH) {
            throw new WarehouseBusinessException(
                    "Ghi chú kiểm kê không được vượt quá " + MAX_AUDIT_NOTE_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Product product = em.find(Product.class, productId);
            if (product == null) {
                tx.rollback();
                throw new WarehouseBusinessException("Không tìm thấy sản phẩm #" + productId + ".");
            }
            int systemQty = product.getStockQuantity();
            em.detach(product);

            int difference = actualQuantity - systemQty;
            if (difference != 0 && trimmedNote.isEmpty()) {
                tx.rollback();
                throw new WarehouseBusinessException(
                        "Vui lòng nhập lý do điều chỉnh khi tồn thực tế (" + actualQuantity
                                + ") chênh lệch với tồn hệ thống (" + systemQty + ").");
            }

            int updatedRows = em.createQuery(
                            "UPDATE Product p SET p.stockQuantity = :actual WHERE p.productId = :id")
                    .setParameter("actual", actualQuantity)
                    .setParameter("id", productId)
                    .executeUpdate();
            if (updatedRows != 1) {
                tx.rollback();
                throw new WarehouseBusinessException("Không thể cập nhật tồn kho kiểm kê cho sản phẩm #" + productId + ".");
            }

            StockAudit audit = new StockAudit();
            audit.setProductId(productId);
            audit.setStaffId(staffId);
            audit.setSystemQuantity(systemQty);
            audit.setActualQuantity(actualQuantity);
            audit.setDifference(difference);
            audit.setNote(trimmedNote.isEmpty() ? "Kiểm kê khớp tồn kho hệ thống" : trimmedNote);
            audit.setCreatedDate(LocalDateTime.now().withNano(0));
            em.persist(audit);
            em.flush();

            int generatedId = audit.getAuditId();
            tx.commit();
            return generatedId;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public List<StockAudit> findRecentAudits(int limit) {
        int safeLimit = limit > 0 ? Math.min(limit, 50) : 10;
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<StockAudit> audits = em.createQuery(
                            "SELECT a FROM StockAudit a JOIN FETCH a.product JOIN FETCH a.staff "
                          + "ORDER BY a.auditId DESC",
                            StockAudit.class)
                    .setMaxResults(safeLimit)
                    .getResultList();
            for (StockAudit a : audits) {
                a.setProductName(a.getProduct() != null ? a.getProduct().getProductName() : "Sản phẩm #" + a.getProductId());
                a.setStaffName(a.getStaff() != null ? a.getStaff().getFullname() : "Nhân viên #" + a.getStaffId());
                em.detach(a);
                a.setProduct(null);
                a.setStaff(null);
            }
            return audits;
        } finally {
            em.close();
        }
    }

    @SuppressWarnings("unchecked")
    public List<ShipmentRecord> findRecentShipments(int limit) {
        int safeLimit = limit > 0 ? Math.min(limit, 50) : 10;
        String sql = "SELECT o.order_id, o.created_date, cu.fullname AS customer_name, "
                + "       st.fullname AS staff_name, o.status "
                + "FROM Orders o "
                + "INNER JOIN Users cu ON o.customer_id = cu.user_id "
                + "LEFT JOIN Users st ON o.staff_id = st.user_id "
                + "WHERE o.status IN ('SHIPPING', 'COMPLETED') "
                + "ORDER BY o.order_id DESC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            if (rows.isEmpty()) {
                return Collections.emptyList();
            }

            Map<Integer, ShipmentRecord> byOrderId = new LinkedHashMap<>();
            List<Integer> orderIds = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                ShipmentRecord rec = new ShipmentRecord();
                rec.setOrderId(((Number) row[0]).intValue());
                rec.setCreatedDate(toLocalDateTime(row[1]));
                rec.setCustomerName((String) row[2]);
                rec.setStaffName((String) row[3]);
                rec.setStatus((String) row[4]);
                byOrderId.put(rec.getOrderId(), rec);
                orderIds.add(rec.getOrderId());
            }

            String detailSql = "SELECT od.order_id, p.product_name, od.quantity "
                    + "FROM OrderDetails od "
                    + "LEFT JOIN Products p ON od.product_id = p.product_id "
                    + "WHERE od.order_id IN (:ids) "
                    + "ORDER BY od.order_detail_id ASC";
            List<Object[]> detailRows = em.createNativeQuery(detailSql)
                    .setParameter("ids", orderIds)
                    .getResultList();

            Map<Integer, List<String>> parts = new HashMap<>();
            for (Object[] d : detailRows) {
                int oId = ((Number) d[0]).intValue();
                String pName = d[1] != null ? (String) d[1] : "Sản phẩm";
                int qty = ((Number) d[2]).intValue();
                ShipmentRecord rec = byOrderId.get(oId);
                if (rec != null) {
                    rec.setTotalQuantity(rec.getTotalQuantity() + qty);
                    parts.computeIfAbsent(oId, k -> new ArrayList<>()).add(pName + " (x" + qty + ")");
                }
            }
            for (ShipmentRecord rec : byOrderId.values()) {
                List<String> list = parts.get(rec.getOrderId());
                rec.setProductSummary(list != null && !list.isEmpty() ? String.join(", ", list) : "—");
            }
            return new ArrayList<>(byOrderId.values());
        } finally {
            em.close();
        }
    }

    @SuppressWarnings("unchecked")
    public List<StockReceipt> findRecentReceipts(int limit) {
        int safeLimit = limit > 0 ? Math.min(limit, 50) : 10;
        String sql = "SELECT sr.receipt_id, sr.supplier_id, sr.warehouse_staff_id, sr.receipt_date, sr.status, "
                + "       sp.supplier_name, u.fullname AS staff_name "
                + "FROM StockReceipts sr "
                + "INNER JOIN Suppliers sp ON sr.supplier_id = sp.supplier_id "
                + "INNER JOIN Users u ON sr.warehouse_staff_id = u.user_id "
                + "ORDER BY sr.receipt_id DESC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            if (rows.isEmpty()) {
                return Collections.emptyList();
            }

            Map<Integer, StockReceipt> byId = new LinkedHashMap<>();
            List<Integer> receiptIds = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                StockReceipt sr = new StockReceipt();
                sr.setReceiptId(((Number) row[0]).intValue());
                sr.setSupplierId(((Number) row[1]).intValue());
                sr.setWarehouseStaffId(((Number) row[2]).intValue());
                sr.setReceiptDate(toLocalDate(row[3]));
                sr.setStatus((String) row[4]);
                sr.setSupplierName((String) row[5]);
                sr.setStaffName((String) row[6]);
                byId.put(sr.getReceiptId(), sr);
                receiptIds.add(sr.getReceiptId());
            }

            String detailSql = "SELECT srd.receipt_id, p.product_name, srd.quantity, srd.import_price "
                    + "FROM StockReceiptDetails srd "
                    + "LEFT JOIN Products p ON srd.product_id = p.product_id "
                    + "WHERE srd.receipt_id IN (:ids) "
                    + "ORDER BY srd.receipt_detail_id ASC";
            List<Object[]> detailRows = em.createNativeQuery(detailSql)
                    .setParameter("ids", receiptIds)
                    .getResultList();

            Map<Integer, List<String>> summaryParts = new HashMap<>();
            for (Object[] dRow : detailRows) {
                int rId = ((Number) dRow[0]).intValue();
                String prodName = dRow[1] != null ? (String) dRow[1] : "Sản phẩm";
                int qty = ((Number) dRow[2]).intValue();
                BigDecimal impPrice = toBigDecimal(dRow[3]);

                StockReceipt sr = byId.get(rId);
                if (sr != null) {
                    sr.setTotalQuantity(sr.getTotalQuantity() + qty);
                    sr.setTotalAmount(sr.getTotalAmount().add(impPrice.multiply(BigDecimal.valueOf(qty))));
                    summaryParts.computeIfAbsent(rId, k -> new ArrayList<>())
                            .add(prodName + " (x" + qty + ")");
                }
            }

            for (StockReceipt sr : byId.values()) {
                List<String> parts = summaryParts.get(sr.getReceiptId());
                sr.setProductSummary(parts != null && !parts.isEmpty() ? String.join(", ", parts) : "—");
            }
            return new ArrayList<>(byId.values());
        } finally {
            em.close();
        }
    }

    private Integer resolveSupplierId(EntityManager em, Integer requestedSupplierId) {
        if (requestedSupplierId != null && requestedSupplierId > 0) {
            Supplier found = em.find(Supplier.class, requestedSupplierId);
            return found != null ? found.getSupplierId() : null;
        }
        List<Integer> first = em.createQuery(
                        "SELECT s.supplierId FROM Supplier s ORDER BY s.supplierId ASC",
                        Integer.class)
                .setMaxResults(1)
                .getResultList();
        return first.isEmpty() ? null : first.get(0);
    }

    private String buildInventoryWhereClause(String keyword, Integer categoryId, String stockFilter) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.product_name LIKE :keyword ESCAPE '\\' OR ISNULL(p.specs, N'') LIKE :keyword ESCAPE '\\')");
        }
        if (categoryId != null && categoryId > 0) {
            where.append(" AND (p.category_id = :categoryId OR c.parent_id = :categoryId)");
        }
        String normalized = stockFilter == null ? "" : stockFilter.trim().toLowerCase(Locale.ROOT);
        if ("out".equals(normalized) || "out_of_stock".equals(normalized)) {
            where.append(" AND p.stock_quantity = 0");
        } else if ("low".equals(normalized) || "low_stock".equals(normalized)) {
            where.append(" AND p.stock_quantity > 0 AND p.stock_quantity <= 5");
        } else if ("in".equals(normalized) || "in_stock".equals(normalized)) {
            where.append(" AND p.stock_quantity > 5");
        }
        return where.toString();
    }

    private void applyInventoryParameters(Query query, String keyword, Integer categoryId) {
        if (keyword != null && !keyword.isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword) + "%");
        }
        if (categoryId != null && categoryId > 0) {
            query.setParameter("categoryId", categoryId);
        }
    }

    private String normalizeKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
    }

    private String escapeLike(String raw) {
        return raw.replace("\\", "\\\\")
                  .replace("%", "\\%")
                  .replace("_", "\\_")
                  .replace("[", "\\[");
    }

    private Product mapProductRow(Object[] row) {
        Product p = new Product();
        p.setProductId(((Number) row[0]).intValue());
        p.setCategoryId(((Number) row[1]).intValue());
        p.setProductName((String) row[2]);
        p.setSpecs((String) row[3]);
        p.setPrice(toBigDecimal(row[4]));
        p.setStockQuantity(((Number) row[5]).intValue());
        p.setAvailable(toBoolean(row[6]));
        p.setCategoryName((String) row[7]);
        return p;
    }

    private long toLong(Object val) {
        return (val instanceof Number) ? ((Number) val).longValue() : 0L;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        return new BigDecimal(val.toString());
    }

    private boolean toBoolean(Object val) {
        if (val instanceof Boolean) {
            return (Boolean) val;
        }
        if (val instanceof Number) {
            return ((Number) val).intValue() != 0;
        }
        return Boolean.parseBoolean(String.valueOf(val));
    }

    private LocalDate toLocalDate(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDate) {
            return (LocalDate) val;
        }
        if (val instanceof Date) {
            return ((Date) val).toLocalDate();
        }
        return LocalDate.parse(val.toString().substring(0, 10));
    }

    private LocalDateTime toLocalDateTime(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDateTime) {
            return (LocalDateTime) val;
        }
        if (val instanceof Timestamp) {
            return ((Timestamp) val).toLocalDateTime();
        }
        return null;
    }
}
