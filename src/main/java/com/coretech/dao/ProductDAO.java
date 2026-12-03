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
          + "       p.stock_quantity, p.is_available, c.category_name, "
          + "       (SELECT COUNT(*) FROM OrderDetails od WHERE od.product_id = p.product_id) AS order_detail_count, "
          + "       (SELECT COUNT(*) FROM Reviews rv WHERE rv.product_id = p.product_id) AS review_count, "
          + "       (SELECT COUNT(*) FROM StockReceiptDetails srd WHERE srd.product_id = p.product_id) AS stock_receipt_detail_count "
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
        p.setCategoryName((String) row[7]);
        p.setOrderDetailCount(((Number) row[8]).intValue());
        p.setReviewCount(((Number) row[9]).intValue());
        p.setStockReceiptDetailCount(((Number) row[10]).intValue());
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
