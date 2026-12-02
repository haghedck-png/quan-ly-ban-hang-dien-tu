package com.coretech.dao;

import com.coretech.entity.User;
import com.coretech.util.JPAUtil;
import com.coretech.util.PasswordUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp các phương thức đăng ký trong UserDAO bằng JPA trên CSDL QLBHDTnew (tự xóa dữ liệu tạm)
class UserDAOTest {

    private final UserDAO userDAO = new UserDAO();

    @Test
    void existsByUsername_kiemTraTonTaiKhongPhanBietHoaThuong() {
        assertTrue(userDAO.existsByUsername("admin"));
        assertTrue(userDAO.existsByUsername("ADMIN"));
        assertFalse(userDAO.existsByUsername("user_chua_ton_tai_xyz"));
        assertFalse(userDAO.existsByUsername(""));
        assertFalse(userDAO.existsByUsername("   "));
        assertFalse(userDAO.existsByUsername(null));
    }

    @Test
    void existsByEmail_kiemTraTonTaiVaGiaTriRongNull() {
        assertTrue(userDAO.existsByEmail("admin@coretech.vn"));
        assertFalse(userDAO.existsByEmail(""));
        assertFalse(userDAO.existsByEmail("   "));
        assertFalse(userDAO.existsByEmail(null));
        assertFalse(userDAO.existsByEmail("chua_co@coretech.vn"));
    }

    @Test
    void insertCustomer_chenKhachHangEmailPhoneRongHoacNull_vaXoaSachSauTest() {
        long countBefore = countUsers();
        String tempUsername1 = "tmp_reg_empty_" + System.currentTimeMillis();
        String tempUsername2 = "tmp_reg_null_" + System.currentTimeMillis();

        try {
            // Kịch bản 3a: email = "", phone = "" -> lưu thành SQL NULL (không vi phạm UX_Users_Email)
            User u1 = new User();
            u1.setUsername(tempUsername1);
            u1.setPassword(PasswordUtil.hashPassword("123456"));
            u1.setFullname("Khách Thử Nghiệm 1");
            u1.setEmail("");
            u1.setPhone("   ");
            assertTrue(userDAO.insertCustomer(u1), "Chèn khách hàng tạm 1 phải trả về true");

            // Kịch bản 3b: email = null, phone = null -> chèn thêm user thứ 2 không email vẫn hợp lệ
            User u2 = new User();
            u2.setUsername(tempUsername2);
            u2.setPassword(PasswordUtil.hashPassword("123456"));
            u2.setFullname("Khách Thử Nghiệm 2");
            u2.setEmail(null);
            u2.setPhone(null);
            assertTrue(userDAO.insertCustomer(u2), "Chèn khách hàng tạm 2 phải trả về true");

            // Kịch bản 4: đọc lại bằng findByUsername và xác nhận role_name, is_active, email, phone, password
            User found1 = userDAO.findByUsername(tempUsername1);
            assertNotNull(found1);
            assertEquals("CUSTOMER", found1.getRoleName());
            assertTrue(found1.isIsActive());
            assertNull(found1.getEmail());
            assertNull(found1.getPhone());
            assertNotNull(found1.getPassword());
            assertTrue(found1.getPassword().startsWith("$2a$"));
            assertTrue(PasswordUtil.checkPassword("123456", found1.getPassword()));

            User found2 = userDAO.findByUsername(tempUsername2);
            assertNotNull(found2);
            assertEquals("CUSTOMER", found2.getRoleName());
            assertTrue(found2.isIsActive());
            assertNull(found2.getEmail());
            assertNull(found2.getPhone());
            assertTrue(found2.getPassword().startsWith("$2a$"));
        } finally {
            // Kịch bản 5: xóa sạch toàn bộ bản ghi tạm khỏi bảng Users
            deleteUserByUsername(tempUsername1);
            deleteUserByUsername(tempUsername2);
        }

        assertFalse(userDAO.existsByUsername(tempUsername1));
        assertFalse(userDAO.existsByUsername(tempUsername2));
        assertEquals(countBefore, countUsers(), "Số dòng bảng Users sau khi xóa tạm phải giữ nguyên như ban đầu");
    }

    private long countUsers() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT COUNT(u) FROM User u", Long.class).getSingleResult();
        } finally {
            em.close();
        }
    }

    private void deleteUserByUsername(String username) {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.createQuery("DELETE FROM User u WHERE u.username = :username")
                    .setParameter("username", username)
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
