package com.coretech.dao;

import com.coretech.entity.Category;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.util.ArrayList;
import java.util.List;

// DAO truy xuất và quản lý bảng Categories bằng JPA (cấu trúc danh mục 2 cấp)
public class CategoryDAO {

    // Lấy toàn bộ danh mục kèm tên cha, số danh mục con, số sản phẩm; gom con ngay dưới cha
    @SuppressWarnings("unchecked")
    public List<Category> findAll() {
        String sql = "SELECT c.category_id, c.parent_id, c.category_name, p.category_name AS parent_name, "
                   + "       (SELECT COUNT(*) FROM Categories ch WHERE ch.parent_id = c.category_id) AS child_count, "
                   + "       (SELECT COUNT(*) FROM Products pr WHERE pr.category_id = c.category_id) AS product_count "
                   + "FROM Categories c "
                   + "LEFT JOIN Categories p ON c.parent_id = p.category_id "
                   + "ORDER BY ISNULL(c.parent_id, c.category_id), "
                   + "         CASE WHEN c.parent_id IS NULL THEN 0 ELSE 1 END, "
                   + "         c.category_id";
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql).getResultList();
            List<Category> list = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                list.add(mapNativeRow(row));
            }
            return list;
        } finally {
            em.close();
        }
    }

    // Lấy danh sách danh mục gốc (parent_id IS NULL) phục vụ dropdown chọn danh mục cha
    public List<Category> findRootCategories() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT c FROM Category c WHERE c.parentId IS NULL ORDER BY c.categoryId ASC",
                            Category.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    // Tìm danh mục theo ID kèm parentName, childCount, productCount
    @SuppressWarnings("unchecked")
    public Category findById(int categoryId) {
        String sql = "SELECT c.category_id, c.parent_id, c.category_name, p.category_name AS parent_name, "
                   + "       (SELECT COUNT(*) FROM Categories ch WHERE ch.parent_id = c.category_id) AS child_count, "
                   + "       (SELECT COUNT(*) FROM Products pr WHERE pr.category_id = c.category_id) AS product_count "
                   + "FROM Categories c "
                   + "LEFT JOIN Categories p ON c.parent_id = p.category_id "
                   + "WHERE c.category_id = :id";
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("id", categoryId)
                    .getResultList();
            if (!rows.isEmpty()) {
                return mapNativeRow(rows.get(0));
            }
            return null;
        } finally {
            em.close();
        }
    }

    // Kiểm tra trùng tên danh mục toàn bảng (hỗ trợ loại trừ ID hiện tại khi sửa)
    public boolean existsByName(String categoryName, Integer excludeCategoryId) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            return false;
        }
        String trimmed = categoryName.trim();
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String jpql = (excludeCategoryId == null)
                    ? "SELECT COUNT(c) FROM Category c WHERE c.categoryName = :name"
                    : "SELECT COUNT(c) FROM Category c WHERE c.categoryName = :name AND c.categoryId <> :excludeId";
            TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                    .setParameter("name", trimmed);
            if (excludeCategoryId != null) {
                query.setParameter("excludeId", excludeCategoryId);
            }
            Long count = query.getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Kiểm tra categoryId có tồn tại và là danh mục gốc (parent_id IS NULL) hay không
    public boolean isRootCategory(int categoryId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                            "SELECT COUNT(c) FROM Category c WHERE c.categoryId = :id AND c.parentId IS NULL",
                            Long.class)
                    .setParameter("id", categoryId)
                    .getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Đếm số danh mục con trực thuộc categoryId
    public int countChildren(int categoryId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                            "SELECT COUNT(c) FROM Category c WHERE c.parentId = :id",
                            Long.class)
                    .setParameter("id", categoryId)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } finally {
            em.close();
        }
    }

    // Đếm số sản phẩm trực tiếp thuộc categoryId (dùng Native Query vì chưa có Entity Product)
    public int countProducts(int categoryId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object result = em.createNativeQuery("SELECT COUNT(*) FROM Products WHERE category_id = :id")
                    .setParameter("id", categoryId)
                    .getSingleResult();
            return (result instanceof Number) ? ((Number) result).intValue() : 0;
        } finally {
            em.close();
        }
    }

    // Thêm danh mục mới và trả về category_id tự tăng (trả -1 nếu thất bại)
    public int insert(Category category) {
        if (category == null) {
            return -1;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (category.getCategoryName() != null) {
                category.setCategoryName(category.getCategoryName().trim());
            }
            em.persist(category);
            tx.commit();
            return category.getCategoryId() > 0 ? category.getCategoryId() : -1;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Cập nhật parent_id và category_name theo category_id
    public boolean update(Category category) {
        if (category == null) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Category managed = em.find(Category.class, category.getCategoryId());
            if (managed == null) {
                tx.rollback();
                return false;
            }
            managed.setParentId(category.getParentId());
            managed.setCategoryName(category.getCategoryName() != null ? category.getCategoryName().trim() : null);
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

    // Xóa danh mục theo category_id
    public boolean delete(int categoryId) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Category managed = em.find(Category.class, categoryId);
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

    private Category mapNativeRow(Object[] row) {
        Category c = new Category();
        c.setCategoryId(((Number) row[0]).intValue());
        c.setParentId(row[1] == null ? null : ((Number) row[1]).intValue());
        c.setCategoryName((String) row[2]);
        c.setParentName((String) row[3]);
        c.setChildCount(((Number) row[4]).intValue());
        c.setProductCount(((Number) row[5]).intValue());
        return c;
    }
}
