package com.coretech.dao;

import com.coretech.entity.Role;
import com.coretech.entity.User;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

// DAO truy xuất và quản lý bảng Users và Roles bằng JPA (Hibernate 6) trên QLBHDTnew
public class UserDAO {

    private static final Logger LOGGER = Logger.getLogger(UserDAO.class.getName());

    private static final Set<String> VALID_ROLES = Set.of(
            "ADMIN", "SALES", "WAREHOUSE", "TECHNICAL", "CUSTOMER"
    );

    private static final String SELECT_USER_ADMIN_COLUMNS =
            "SELECT u.user_id, u.role_id, u.username, u.fullname, u.email, u.phone, u.is_active, r.role_name "
          + "FROM Users u "
          + "INNER JOIN Roles r ON u.role_id = r.role_id ";

    // Tìm người dùng theo username kèm role_name phục vụ đăng nhập và phân quyền
    public User findByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<User> results = em.createQuery(
                            "SELECT u FROM User u JOIN FETCH u.role WHERE u.username = :username",
                            User.class)
                    .setParameter("username", username.trim())
                    .setMaxResults(1)
                    .getResultList();
            if (!results.isEmpty()) {
                User user = results.get(0);
                // Gán roleName trước khi đóng EntityManager để tránh LazyInitializationException ở JSP/Filter
                if (user.getRole() != null) {
                    user.setRoleName(user.getRole().getRoleName());
                }
                return user;
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi truy van UserDAO.findByUsername", e);
        } finally {
            em.close();
        }
        return null;
    }

    // Kiểm tra username đã tồn tại trong bảng Users chưa (collation Vietnamese_100_CI_AS không phân biệt hoa thường)
    public boolean existsByUsername(String username) {
        return existsByUsername(username, null);
    }

    // Kiểm tra trùng username không phân biệt hoa thường, loại trừ chính excludeUserId khi cập nhật
    public boolean existsByUsername(String username, Integer excludeUserId) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        String trimmed = username.trim();
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String jpql = (excludeUserId == null)
                    ? "SELECT COUNT(u) FROM User u WHERE LOWER(u.username) = LOWER(:username)"
                    : "SELECT COUNT(u) FROM User u WHERE LOWER(u.username) = LOWER(:username) AND u.userId <> :excludeId";
            TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                    .setParameter("username", trimmed);
            if (excludeUserId != null) {
                query.setParameter("excludeId", excludeUserId);
            }
            Long count = query.getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Kiểm tra email đã tồn tại trong bảng Users chưa
    public boolean existsByEmail(String email) {
        return existsByEmail(email, null);
    }

    // Kiểm tra trùng email không phân biệt hoa thường, loại trừ chính excludeUserId khi cập nhật
    public boolean existsByEmail(String email, Integer excludeUserId) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        String trimmed = email.trim();
        EntityManager em = JPAUtil.getEntityManager();
        try {
            String jpql = (excludeUserId == null)
                    ? "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)"
                    : "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email) AND u.userId <> :excludeId";
            TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                    .setParameter("email", trimmed);
            if (excludeUserId != null) {
                query.setParameter("excludeId", excludeUserId);
            }
            Long count = query.getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Chèn tài khoản khách hàng mới với role_id lấy động theo role_name = 'CUSTOMER' và is_active = 1
    public boolean insertCustomer(User user) {
        if (user == null) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Role customerRole = findRoleByName(em, "CUSTOMER");
            if (customerRole == null) {
                tx.rollback();
                return false;
            }

            user.setRoleId(customerRole.getRoleId());
            user.setRoleName(customerRole.getRoleName());
            user.setIsActive(true);
            normalizeUserContactFields(user);

            em.persist(user);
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

    // ==================== QUẢN LÝ NGƯỜI DÙNG PHÍA ADMIN (/admin/users) ====================

    // Lấy danh sách người dùng theo bộ lọc và phân trang (chống tràn offset, không trả password hash)
    @SuppressWarnings("unchecked")
    public List<User> findFiltered(String keyword, String roleName, Boolean isActive, int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String normalizedRole = normalizeValidRole(roleName);
        String sql = SELECT_USER_ADMIN_COLUMNS
                + buildFilterWhereClause(keyword, normalizedRole, isActive)
                + " ORDER BY u.user_id ASC "
                + " OFFSET :offset ROWS FETCH NEXT :pageSize ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, normalizedRole);
            query.setParameter("offset", (int) offset);
            query.setParameter("pageSize", safePageSize);

            List<Object[]> rows = query.getResultList();
            List<User> users = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                users.add(mapAdminUserRow(row));
            }
            return users;
        } finally {
            em.close();
        }
    }

    // Đếm tổng số người dùng thỏa bộ lọc phục vụ phân trang
    public long countFiltered(String keyword, String roleName, Boolean isActive) {
        String normalizedRole = normalizeValidRole(roleName);
        String sql = "SELECT COUNT(*) FROM Users u "
                + "INNER JOIN Roles r ON u.role_id = r.role_id "
                + buildFilterWhereClause(keyword, normalizedRole, isActive);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyFilterParameters(query, keyword, normalizedRole);
            Object result = query.getSingleResult();
            return (result instanceof Number) ? ((Number) result).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    // Tìm người dùng theo user_id kèm role_name (xóa sạch password hash trước khi trả ra tầng Controller/JSP)
    @SuppressWarnings("unchecked")
    public User findById(int userId) {
        if (userId <= 0) {
            return null;
        }
        String sql = SELECT_USER_ADMIN_COLUMNS + "WHERE u.user_id = :id";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("id", userId)
                    .getResultList();
            if (!rows.isEmpty()) {
                return mapAdminUserRow(rows.get(0));
            }
            return null;
        } finally {
            em.close();
        }
    }

    // Admin thêm tài khoản mới với vai trò hợp lệ (mật khẩu đã băm BCrypt), trả về user_id mới (> 0) hoặc -1
    public int insertByAdmin(User user) {
        if (user == null) {
            return -1;
        }
        String validRole = normalizeValidRole(user.getRoleName());
        if (validRole == null) {
            return -1;
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Role role = findRoleByName(em, validRole);
            if (role == null) {
                tx.rollback();
                return -1;
            }

            user.setRoleId(role.getRoleId());
            user.setRoleName(role.getRoleName());
            normalizeUserContactFields(user);

            em.persist(user);
            tx.commit();
            return user.getUserId() > 0 ? user.getUserId() : -1;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Admin cập nhật thông tin tài khoản; chỉ thay mật khẩu khi user.getPassword() khác null/rỗng
    public boolean updateByAdmin(User user) {
        if (user == null || user.getUserId() <= 0) {
            return false;
        }
        String validRole = normalizeValidRole(user.getRoleName());
        if (validRole == null) {
            return false;
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User managed = em.find(User.class, user.getUserId());
            if (managed == null) {
                tx.rollback();
                return false;
            }

            Role role = findRoleByName(em, validRole);
            if (role == null) {
                tx.rollback();
                return false;
            }

            managed.setRoleId(role.getRoleId());
            if (user.getFullname() != null) {
                managed.setFullname(user.getFullname().trim());
            }
            String email = (user.getEmail() != null) ? user.getEmail().trim() : "";
            managed.setEmail(email.isEmpty() ? null : email);

            String phone = (user.getPhone() != null) ? user.getPhone().trim() : "";
            managed.setPhone(phone.isEmpty() ? null : phone);

            managed.setIsActive(user.isIsActive());

            // Chỉ đổi mật khẩu khi Admin có nhập mật khẩu mới (đã băm BCrypt)
            if (user.getPassword() != null && !user.getPassword().isEmpty()) {
                managed.setPassword(user.getPassword());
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

    // Bật / tắt trạng thái hoạt động (is_active) của người dùng
    public boolean toggleActive(int userId, boolean active) {
        if (userId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User managed = em.find(User.class, userId);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            managed.setIsActive(active);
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

    // Xóa cứng tài khoản theo user_id (chỉ gọi sau khi đã kiểm tra sạch khóa ngoại)
    public boolean delete(int userId) {
        if (userId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            User managed = em.find(User.class, userId);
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

    // Đếm số đơn hàng liên quan tới userId (cả vai trò khách hàng lẫn nhân viên xử lý)
    public int countOrders(int userId) {
        return countForeignKeyRefs(
                "SELECT COUNT(*) FROM Orders WHERE customer_id = :id OR staff_id = :id", userId);
    }

    // Đếm số đánh giá sản phẩm của userId
    public int countReviews(int userId) {
        return countForeignKeyRefs(
                "SELECT COUNT(*) FROM Reviews WHERE user_id = :id", userId);
    }

    // Đếm số yêu cầu bảo hành/đổi trả liên quan tới userId (cả khách gửi lẫn kỹ thuật viên)
    public int countWarrantyRequests(int userId) {
        return countForeignKeyRefs(
                "SELECT COUNT(*) FROM WarrantyRequests WHERE user_id = :id OR tech_staff_id = :id", userId);
    }

    // Đếm số phiếu nhập kho do nhân viên kho userId lập
    public int countStockReceipts(int userId) {
        return countForeignKeyRefs(
                "SELECT COUNT(*) FROM StockReceipts WHERE warehouse_staff_id = :id", userId);
    }

    private int countForeignKeyRefs(String nativeSql, int userId) {
        if (userId <= 0) {
            return 0;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object result = em.createNativeQuery(nativeSql)
                    .setParameter("id", userId)
                    .getSingleResult();
            return (result instanceof Number) ? ((Number) result).intValue() : 0;
        } finally {
            em.close();
        }
    }

    private Role findRoleByName(EntityManager em, String roleName) {
        List<Role> roles = em.createQuery(
                        "SELECT r FROM Role r WHERE r.roleName = :roleName",
                        Role.class)
                .setParameter("roleName", roleName)
                .setMaxResults(1)
                .getResultList();
        return roles.isEmpty() ? null : roles.get(0);
    }

    private void normalizeUserContactFields(User user) {
        if (user.getUsername() != null) {
            user.setUsername(user.getUsername().trim());
        }
        if (user.getFullname() != null) {
            user.setFullname(user.getFullname().trim());
        }
        // Chuẩn hóa email/phone rỗng thành null để không vi phạm chỉ mục UX_Users_Email
        String email = (user.getEmail() != null) ? user.getEmail().trim() : "";
        user.setEmail(email.isEmpty() ? null : email);

        String phone = (user.getPhone() != null) ? user.getPhone().trim() : "";
        user.setPhone(phone.isEmpty() ? null : phone);
    }

    private String normalizeValidRole(String roleName) {
        if (roleName == null || roleName.trim().isEmpty()) {
            return null;
        }
        String upper = roleName.trim().toUpperCase(Locale.ROOT);
        return VALID_ROLES.contains(upper) ? upper : null;
    }

    private String buildFilterWhereClause(String keyword, String normalizedRole, Boolean isActive) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        if (keyword != null && !keyword.trim().isEmpty()) {
            where.append(" AND (u.username LIKE :keyword ESCAPE '\\' ")
                 .append("OR u.fullname LIKE :keyword ESCAPE '\\' ")
                 .append("OR ISNULL(u.email, '') LIKE :keyword ESCAPE '\\' ")
                 .append("OR ISNULL(u.phone, '') LIKE :keyword ESCAPE '\\')");
        }
        if (normalizedRole != null) {
            where.append(" AND r.role_name = :roleName");
        }
        if (Boolean.TRUE.equals(isActive)) {
            where.append(" AND u.is_active = 1");
        } else if (Boolean.FALSE.equals(isActive)) {
            where.append(" AND u.is_active = 0");
        }
        return where.toString();
    }

    private void applyFilterParameters(Query query, String keyword, String normalizedRole) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword.trim()) + "%");
        }
        if (normalizedRole != null) {
            query.setParameter("roleName", normalizedRole);
        }
    }

    private String escapeLike(String raw) {
        return raw.replace("\\", "\\\\")
                  .replace("%", "\\%")
                  .replace("_", "\\_")
                  .replace("[", "\\[");
    }

    private User mapAdminUserRow(Object[] row) {
        User u = new User();
        u.setUserId(((Number) row[0]).intValue());
        u.setRoleId(((Number) row[1]).intValue());
        u.setUsername((String) row[2]);
        u.setPassword(null);
        u.setFullname((String) row[3]);
        u.setEmail((String) row[4]);
        u.setPhone((String) row[5]);
        u.setIsActive(toBoolean(row[6]));
        u.setRoleName((String) row[7]);
        return u;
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
