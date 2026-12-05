package com.coretech.dao;

import com.coretech.entity.User;
import com.coretech.util.JPAUtil;
import com.coretech.util.PasswordUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import org.junit.jupiter.api.Test;

import java.util.List;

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

    @Test
    void findFilteredVaCountFilteredVaDemKhoaNgoai_khopDuLieuMau() {
        long totalAll = userDAO.countFiltered(null, null, null);
        assertTrue(totalAll >= 7);

        // Lọc theo vai trò SALES -> có sales01, không trả password hash
        List<User> salesList = userDAO.findFiltered("sales01", "SALES", Boolean.TRUE, 1, 10);
        assertEquals(1, salesList.size());
        assertEquals("sales01", salesList.get(0).getUsername());
        assertEquals("SALES", salesList.get(0).getRoleName());
        assertNull(salesList.get(0).getPassword(), "Danh sách admin không được trả password hash");

        // Lọc tài khoản bị khóa -> có khach03
        List<User> lockedList = userDAO.findFiltered("khach03", "CUSTOMER", Boolean.FALSE, 1, 10);
        assertEquals(1, lockedList.size());
        assertFalse(lockedList.get(0).isIsActive());

        // Chống tràn offset -> trả danh sách rỗng, không văng lỗi
        assertTrue(userDAO.findFiltered(null, null, null, Integer.MAX_VALUE, 10).isEmpty());

        // Đếm khóa ngoại trên dữ liệu mẫu: khach01 (5) có đơn/đánh giá/bảo hành, kho01 (3) có phiếu nhập
        assertTrue(userDAO.countOrders(5) >= 3);
        assertTrue(userDAO.countReviews(5) >= 2);
        assertTrue(userDAO.countWarrantyRequests(5) >= 2);
        assertTrue(userDAO.countStockReceipts(3) >= 3);

        // Loại trừ chính userId khi kiểm tra trùng
        assertFalse(userDAO.existsByUsername("admin", 1));
        assertFalse(userDAO.existsByEmail("admin@coretech.vn", 1));
        assertTrue(userDAO.existsByUsername("admin", 2));
    }

    @Test
    void adminCrudUser_themSuaGiuMatKhauDoiMatKhauKhoaVaXoaSach() {
        long countBefore = countUsers();
        String uname = "tmp_adm_" + System.currentTimeMillis();
        String email = uname + "@coretech.vn";
        int createdId = -1;

        try {
            User u = new User();
            u.setUsername(uname);
            u.setFullname("Nhân Viên Tạm");
            u.setEmail(email);
            u.setPhone("0909888777");
            u.setRoleName("SALES");
            u.setIsActive(true);
            u.setPassword(PasswordUtil.hashPassword("pass123"));

            createdId = userDAO.insertByAdmin(u);
            assertTrue(createdId > 0);

            User loaded = userDAO.findById(createdId);
            assertNotNull(loaded);
            assertEquals("SALES", loaded.getRoleName());
            assertNull(loaded.getPassword(), "findById không được lộ password hash");

            // Cập nhật KHÔNG đổi mật khẩu (password = null) -> giữ nguyên hash cũ "pass123"
            User editNoPass = new User();
            editNoPass.setUserId(createdId);
            editNoPass.setFullname("Nhân Viên Đã Sửa");
            editNoPass.setEmail(email);
            editNoPass.setPhone("0909888666");
            editNoPass.setRoleName("WAREHOUSE");
            editNoPass.setIsActive(true);
            editNoPass.setPassword(null);
            assertTrue(userDAO.updateByAdmin(editNoPass));

            User afterNoPass = userDAO.findByUsername(uname);
            assertNotNull(afterNoPass);
            assertEquals("WAREHOUSE", afterNoPass.getRoleName());
            assertEquals("Nhân Viên Đã Sửa", afterNoPass.getFullname());
            assertTrue(PasswordUtil.checkPassword("pass123", afterNoPass.getPassword()), "Phải giữ nguyên mật khẩu cũ");

            // Cập nhật CÓ đổi mật khẩu -> hash mới khớp "newpass99"
            editNoPass.setPassword(PasswordUtil.hashPassword("newpass99"));
            assertTrue(userDAO.updateByAdmin(editNoPass));
            User afterNewPass = userDAO.findByUsername(uname);
            assertTrue(PasswordUtil.checkPassword("newpass99", afterNewPass.getPassword()));

            // Khóa & mở khóa tài khoản
            assertTrue(userDAO.toggleActive(createdId, false));
            assertFalse(userDAO.findById(createdId).isIsActive());
            assertTrue(userDAO.toggleActive(createdId, true));
            assertTrue(userDAO.findById(createdId).isIsActive());

            // Xóa sạch tài khoản tạm (không dính FK)
            assertTrue(userDAO.delete(createdId));
            assertNull(userDAO.findById(createdId));
            createdId = -1;
        } finally {
            if (createdId > 0) {
                deleteUserByUsername(uname);
            }
        }

        assertEquals(countBefore, countUsers(), "Số dòng bảng Users sau khi test admin CRUD phải giữ nguyên");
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
