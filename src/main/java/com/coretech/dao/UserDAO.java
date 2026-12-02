package com.coretech.dao;

import com.coretech.entity.Role;
import com.coretech.entity.User;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.util.List;

// DAO truy xuất dữ liệu bảng Users và Roles bằng JPA (Hibernate 6)
public class UserDAO {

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
            System.err.println("Lỗi truy vấn UserDAO.findByUsername: " + e.getMessage());
        } finally {
            em.close();
        }
        return null;
    }

    // Kiểm tra username đã tồn tại trong bảng Users chưa (collation Vietnamese_100_CI_AS không phân biệt hoa thường)
    public boolean existsByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                            "SELECT COUNT(u) FROM User u WHERE u.username = :username",
                            Long.class)
                    .setParameter("username", username.trim())
                    .getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    // Kiểm tra email đã tồn tại trong bảng Users chưa
    public boolean existsByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                            "SELECT COUNT(u) FROM User u WHERE u.email = :email",
                            Long.class)
                    .setParameter("email", email.trim())
                    .getSingleResult();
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
            List<Role> roles = em.createQuery(
                            "SELECT r FROM Role r WHERE r.roleName = :roleName",
                            Role.class)
                    .setParameter("roleName", "CUSTOMER")
                    .setMaxResults(1)
                    .getResultList();
            if (roles.isEmpty()) {
                tx.rollback();
                return false;
            }

            Role customerRole = roles.get(0);
            user.setRoleId(customerRole.getRoleId());
            user.setRoleName(customerRole.getRoleName());
            user.setIsActive(true);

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
}
