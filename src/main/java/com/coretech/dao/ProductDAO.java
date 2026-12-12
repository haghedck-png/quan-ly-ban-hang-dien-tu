package com.coretech.dao;

import com.coretech.entity.Product;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

// DAO truy xuất và quản lý bảng Products bằng JPA/Hibernate 6 trên SQL Server QLBHDTnew
public class ProductDAO {

    private static final String SELECT_PRODUCT_COLUMNS =
            "SELECT p.product_id, p.category_id, p.product_name, p.specs, p.price, "
          + "       p.stock_quantity, p.is_available, p.image_url, c.category_name, "
          + "       (SELECT COUNT(*) FROM OrderDetails od WHERE od.product_id = p.product_id) AS order_detail_count, "
          + "       (SELECT COUNT(*) FROM Reviews rv WHERE rv.product_id = p.product_id) AS review_count, "
          + "       (SELECT COUNT(*) FROM StockReceiptDetails srd WHERE srd.product_id = p.product_id) AS stock_receipt_detail_count "
          + "FROM Products p "
          + "LEFT JOIN Categories c ON p.category_id = c.category_id ";

    private static final String SELECT_PUBLIC_COLUMNS =
            "SELECT p.product_id, p.category_id, p.product_name, p.specs, p.price, "
          + "       p.stock_quantity, p.is_available, p.image_url, c.category_name "
          + "FROM Products p "
          + "LEFT JOIN Categories c ON p.category_id = c.category_id ";

    // Lấy danh sách sản phẩm theo bộ lọc và phân trang (điền sẵn categoryName và số lượng tham chiếu FK)
    @SuppressWarnings("unchecked")
    public List<Product> findFiltered(String keyword, Integer categoryId, String status, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String sql = SELECT_PRODUCT_COLUMNS
                + buildFilterWhereClause(keyword, categoryId, status)
                + " ORDER BY p.product_id ASC "
                + " OFFSET :offset ROWS FETCH NEXT :pageSize ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, categoryId);
            query.setParameter("offset", (int) offset);
            query.setParameter("pageSize", safePageSize);

            List<Object[]> rows = query.getResultList();
            List<Product> products = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                products.add(mapNativeRow(row));
            }
            return products;
        } finally {
            em.close();
        }
    }

    // Đếm tổng số sản phẩm thỏa bộ lọc phục vụ phân trang
    public long countFiltered(String keyword, Integer categoryId, String status) {
        String sql = "SELECT COUNT(*) FROM Products p "
                + buildFilterWhereClause(keyword, categoryId, status);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, categoryId);
            Object result = query.getSingleResult();
            return (result instanceof Number) ? ((Number) result).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    // Tìm sản phẩm theo ID kèm categoryName và số lượng tham chiếu từ 3 bảng khóa ngoại
    @SuppressWarnings("unchecked")
    public Product findById(int productId) {
        String sql = SELECT_PRODUCT_COLUMNS + "WHERE p.product_id = :id";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("id", productId)
                    .getResultList();
            if (!rows.isEmpty()) {
                return mapNativeRow(rows.get(0));
            }
            return null;
        } finally {
            em.close();
        }
    }

    // Kiểm tra trùng tên sản phẩm không phân biệt hoa thường (loại trừ chính productId khi sửa)
    public boolean existsByName(String productName, Integer excludeProductId) {
        if (productName == null || productName.trim().isEmpty()) {
            return false;
        }
        String trimmed = productName.trim();
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String jpql = (excludeProductId == null)
                    ? "SELECT COUNT(p) FROM Product p WHERE LOWER(p.productName) = LOWER(:name)"
                    : "SELECT COUNT(p) FROM Product p WHERE LOWER(p.productName) = LOWER(:name) AND p.productId <> :excludeId";
            TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                    .setParameter("name", trimmed);
            if (excludeProductId != null) {
                query.setParameter("excludeId", excludeProductId);
            }
            Long count = query.getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Đếm số dòng chi tiết đơn hàng đang tham chiếu tới productId
    public int countOrderDetails(int productId) {
        return countForeignKeyRefs("SELECT COUNT(*) FROM OrderDetails WHERE product_id = :id", productId);
    }

    // Đếm số đánh giá sản phẩm đang tham chiếu tới productId
    public int countReviews(int productId) {
        return countForeignKeyRefs("SELECT COUNT(*) FROM Reviews WHERE product_id = :id", productId);
    }

    // Đếm số dòng chi tiết phiếu nhập kho đang tham chiếu tới productId
    public int countStockReceiptDetails(int productId) {
        return countForeignKeyRefs("SELECT COUNT(*) FROM StockReceiptDetails WHERE product_id = :id", productId);
    }

    // Thêm sản phẩm mới và trả về product_id tự tăng (> 0 nếu thành công, -1 nếu thất bại)
    public int insert(Product product) {
        if (product == null) {
            return -1;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (product.getProductName() != null) {
                product.setProductName(product.getProductName().trim());
            }
            product.setSpecs(normalizeNullableText(product.getSpecs()));
            product.setImageUrl(normalizeNullableText(product.getImageUrl()));
            em.persist(product);
            tx.commit();
            return product.getProductId() > 0 ? product.getProductId() : -1;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Cập nhật toàn bộ thông tin sản phẩm theo product_id
    public boolean update(Product product) {
        if (product == null) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product managed = em.find(Product.class, product.getProductId());
            if (managed == null) {
                tx.rollback();
                return false;
            }
            managed.setCategoryId(product.getCategoryId());
            managed.setProductName(product.getProductName() != null ? product.getProductName().trim() : null);
            managed.setSpecs(normalizeNullableText(product.getSpecs()));
            managed.setPrice(product.getPrice());
            managed.setStockQuantity(product.getStockQuantity());
            managed.setAvailable(product.isAvailable());
            managed.setImageUrl(normalizeNullableText(product.getImageUrl()));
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

    // Bật / tắt trạng thái đang bán (is_available) theo product_id
    public boolean updateAvailability(int productId, boolean isAvailable) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product managed = em.find(Product.class, productId);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            managed.setAvailable(isAvailable);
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

    // Xóa cứng sản phẩm theo product_id
    public boolean delete(int productId) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Product managed = em.find(Product.class, productId);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            em.remove(managed);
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

    // ==================== TRUY VẤN CÔNG KHAI PHÍA KHÁCH HÀNG (chỉ is_available = 1) ====================

    // Lấy tối đa limit sản phẩm nổi bật/mới đang bán (ưu tiên còn hàng trước, mới nhất trước)
    @SuppressWarnings("unchecked")
    public List<Product> findFeaturedPublicProducts(int limit) {
        int safeLimit = limit > 0 ? limit : 8;
        String sql = SELECT_PUBLIC_COLUMNS
                + "WHERE p.is_available = 1 "
                + "ORDER BY CASE WHEN p.stock_quantity > 0 THEN 0 ELSE 1 END, p.product_id DESC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            return mapPublicRows(rows);
        } finally {
            em.close();
        }
    }

    // Tìm sản phẩm công khai theo ID (chỉ trả về khi is_available = 1; trả null nếu ngừng bán hoặc không tồn tại)
    @SuppressWarnings("unchecked")
    public Product findPublicById(int productId) {
        String sql = SELECT_PUBLIC_COLUMNS + "WHERE p.product_id = :id AND p.is_available = 1";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("id", productId)
                    .getResultList();
            if (!rows.isEmpty()) {
                return mapPublicRow(rows.get(0));
            }
            return null;
        } finally {
            em.close();
        }
    }

    // Lấy danh sách sản phẩm công khai (is_available = 1), hỗ trợ tìm tên/specs, gộp danh mục con, sắp xếp whitelist & phân trang
    @SuppressWarnings("unchecked")
    public List<Product> findPublicProducts(String keyword, Integer categoryId, String sortBy, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 8;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String sql = SELECT_PUBLIC_COLUMNS
                + buildPublicWhereClause(keyword, categoryId)
                + " " + resolvePublicOrderBy(sortBy)
                + " OFFSET :offset ROWS FETCH NEXT :pageSize ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, categoryId);
            query.setParameter("offset", (int) offset);
            query.setParameter("pageSize", safePageSize);
            List<Object[]> rows = query.getResultList();
            return mapPublicRows(rows);
        } finally {
            em.close();
        }
    }

    // Đếm tổng số sản phẩm công khai (is_available = 1) khớp bộ lọc phục vụ phân trang
    public long countPublicProducts(String keyword, Integer categoryId) {
        String sql = "SELECT COUNT(*) FROM Products p "
                + "LEFT JOIN Categories c ON p.category_id = c.category_id "
                + buildPublicWhereClause(keyword, categoryId);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, categoryId);
            Object result = query.getSingleResult();
            return (result instanceof Number) ? ((Number) result).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    // Lấy sản phẩm liên quan đang bán cùng danh mục (hoặc cùng nhóm danh mục cha), loại trừ sản phẩm hiện tại
    @SuppressWarnings("unchecked")
    public List<Product> findRelatedPublicProducts(int categoryId, int excludeProductId, int limit) {
        int safeLimit = limit > 0 ? limit : 4;
        String sql = SELECT_PUBLIC_COLUMNS
                + "WHERE p.is_available = 1 "
                + "  AND p.product_id <> :excludeId "
                + "  AND (p.category_id = :categoryId "
                + "       OR c.parent_id = :categoryId "
                + "       OR (c.parent_id IS NOT NULL "
                + "           AND c.parent_id = (SELECT c2.parent_id FROM Categories c2 WHERE c2.category_id = :categoryId))) "
                + "ORDER BY CASE WHEN p.category_id = :categoryId THEN 0 ELSE 1 END, p.product_id DESC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("excludeId", excludeProductId)
                    .setParameter("categoryId", categoryId)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            return mapPublicRows(rows);
        } finally {
            em.close();
        }
    }

    // Ghép điều kiện WHERE công khai: ép cứng is_available = 1, lọc tên/specs và gộp danh mục cha-con
    private String buildPublicWhereClause(String keyword, Integer categoryId) {
        StringBuilder where = new StringBuilder("WHERE p.is_available = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (p.product_name LIKE :keyword ESCAPE '\\' OR ISNULL(p.specs, N'') LIKE :keyword ESCAPE '\\')");
        }
        if (categoryId != null && categoryId > 0) {
            where.append(" AND (p.category_id = :categoryId OR c.parent_id = :categoryId)");
        }
        return where.toString();
    }

    // Whitelist sắp xếp công khai (tuyệt đối không nối trực tiếp tham số người dùng vào ORDER BY)
    private String resolvePublicOrderBy(String sortBy) {
        String normalized = sortBy == null ? "" : sortBy.trim().toLowerCase(Locale.ROOT);
        if ("price_asc".equals(normalized)) {
            return "ORDER BY p.price ASC, p.product_id DESC";
        }
        if ("price_desc".equals(normalized)) {
            return "ORDER BY p.price DESC, p.product_id DESC";
        }
        return "ORDER BY p.product_id DESC";
    }

    private List<Product> mapPublicRows(List<Object[]> rows) {
        List<Product> products = new ArrayList<>(rows.size());
        for (Object[] row : rows) {
            products.add(mapPublicRow(row));
        }
        return products;
    }

    private Product mapPublicRow(Object[] row) {
        Product p = new Product();
        p.setProductId(((Number) row[0]).intValue());
        p.setCategoryId(((Number) row[1]).intValue());
        p.setProductName((String) row[2]);
        p.setSpecs((String) row[3]);
        p.setPrice(toBigDecimal(row[4]));
        p.setStockQuantity(((Number) row[5]).intValue());
        p.setAvailable(toBoolean(row[6]));
        p.setImageUrl((String) row[7]);
        p.setCategoryName((String) row[8]);
        return p;
    }

    private int countForeignKeyRefs(String nativeSql, int productId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object result = em.createNativeQuery(nativeSql)
                    .setParameter("id", productId)
                    .getSingleResult();
            return (result instanceof Number) ? ((Number) result).intValue() : 0;
        } finally {
            em.close();
        }
    }

    // Ghép điều kiện WHERE chỉ từ các nhánh hằng tĩnh (không nối dữ liệu người dùng vào SQL)
    private String buildFilterWhereClause(String keyword, Integer categoryId, String status) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (p.product_name LIKE :keyword ESCAPE '\\' OR ISNULL(p.specs, N'') LIKE :keyword ESCAPE '\\')");
        }
        if (categoryId != null && categoryId > 0) {
            where.append(" AND p.category_id = :categoryId");
        }
        String normalizedStatus = status == null ? "" : status.trim().toLowerCase(Locale.ROOT);
        if ("available".equals(normalizedStatus)) {
            where.append(" AND p.is_available = 1");
        } else if ("unavailable".equals(normalizedStatus)) {
            where.append(" AND p.is_available = 0");
        } else if ("out_of_stock".equals(normalizedStatus)) {
            where.append(" AND p.stock_quantity = 0");
        }
        return where.toString();
    }

    private void applyFilterParameters(Query query, String keyword, Integer categoryId) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword.trim()) + "%");
        }
        if (categoryId != null && categoryId > 0) {
            query.setParameter("categoryId", categoryId);
        }
    }

    private String escapeLike(String raw) {
        return raw.replace("\\", "\\\\")
                  .replace("%", "\\%")
                  .replace("_", "\\_")
                  .replace("[", "\\[");
    }

    private String normalizeNullableText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Product mapNativeRow(Object[] row) {
        Product p = new Product();
        p.setProductId(((Number) row[0]).intValue());
        p.setCategoryId(((Number) row[1]).intValue());
        p.setProductName((String) row[2]);
        p.setSpecs((String) row[3]);
        p.setPrice(toBigDecimal(row[4]));
        p.setStockQuantity(((Number) row[5]).intValue());
        p.setAvailable(toBoolean(row[6]));
        p.setImageUrl((String) row[7]);
        p.setCategoryName((String) row[8]);
        p.setOrderDetailCount(((Number) row[9]).intValue());
        p.setReviewCount(((Number) row[10]).intValue());
        p.setStockReceiptDetailCount(((Number) row[11]).intValue());
        return p;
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
}
