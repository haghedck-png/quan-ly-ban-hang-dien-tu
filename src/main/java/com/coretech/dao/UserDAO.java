package com.coretech.dao;

import com.coretech.entity.User;
import com.coretech.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// DAO truy xuất dữ liệu bảng Users và Roles
public class UserDAO {

    // Tìm người dùng theo username kèm role_name phục vụ đăng nhập và phân quyền
    public User findByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT u.user_id, u.role_id, u.username, u.password, u.fullname, "
                   + "       u.email, u.phone, u.is_active, r.role_name "
                   + "FROM Users u "
                   + "INNER JOIN Roles r ON u.role_id = r.role_id "
                   + "WHERE u.username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setUserId(rs.getInt("user_id"));
                    user.setRoleId(rs.getInt("role_id"));
                    user.setUsername(rs.getString("username"));
                    user.setPassword(rs.getString("password"));
                    user.setFullname(rs.getString("fullname"));
                    user.setEmail(rs.getString("email"));
                    user.setPhone(rs.getString("phone"));
                    user.setIsActive(rs.getBoolean("is_active"));
                    user.setRoleName(rs.getString("role_name"));
                    return user;
                }
            }
        } catch (SQLException e) {
            System.err.println("Lỗi truy vấn UserDAO.findByUsername: " + e.getMessage());
        }
        return null;
    }

    // Kiểm thử nhanh đọc dữ liệu thật từ CSDL QLBHDTnew
    public static void main(String[] args) {
        UserDAO dao = new UserDAO();

        User admin = dao.findByUsername("admin");
        if (admin != null) {
            System.out.println("ADMIN -> userId=" + admin.getUserId()
                    + ", username=" + admin.getUsername()
                    + ", roleName=" + admin.getRoleName()
                    + ", isActive=" + admin.isIsActive()
                    + ", hasBcrypt2a=" + (admin.getPassword() != null && admin.getPassword().startsWith("$2a$")));
        } else {
            System.out.println("ADMIN -> null");
        }

        User khach03 = dao.findByUsername("khach03");
        if (khach03 != null) {
            System.out.println("KHACH03 -> userId=" + khach03.getUserId()
                    + ", username=" + khach03.getUsername()
                    + ", roleName=" + khach03.getRoleName()
                    + ", isActive=" + khach03.isIsActive());
        } else {
            System.out.println("KHACH03 -> null");
        }

        User missing = dao.findByUsername("khong_ton_tai");
        System.out.println("MISSING -> " + missing);
    }
}
