package com.coretech.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho tiện ích băm mật khẩu PasswordUtil
class PasswordUtilTest {

    // Đọc mã băm của tài khoản admin từ file database/QLBHDTnew.sql
    private String readAdminHashFromSql() throws IOException {
        String sql = Files.readString(Path.of("database", "QLBHDTnew.sql"), StandardCharsets.UTF_8);
        Pattern pattern = Pattern.compile("\\(1,\\s*'admin',\\s*'(\\$2a\\$[^']+)'");
        Matcher matcher = pattern.matcher(sql);
        assertTrue(matcher.find(), "Không tìm thấy mã băm $2a$ của tài khoản admin trong database/QLBHDTnew.sql");
        return matcher.group(1);
    }

    @Test
    void checkPassword_dungMatKhauAdmin_traVeTrue() throws IOException {
        String adminHash = readAdminHashFromSql();
        assertTrue(adminHash.startsWith("$2a$12$"), "Mã băm phải có tiền tố $2a$12$");
        assertEquals(60, adminHash.length(), "Mã băm BCrypt phải dài 60 ký tự");
        assertTrue(PasswordUtil.checkPassword("123456", adminHash));
    }

    @Test
    void checkPassword_saiMatKhauAdmin_traVeFalse() throws IOException {
        String adminHash = readAdminHashFromSql();
        assertFalse(PasswordUtil.checkPassword("sai-mat-khau", adminHash));
    }
}
