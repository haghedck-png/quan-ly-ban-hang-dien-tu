package com.coretech.util;

import org.mindrot.jbcrypt.BCrypt;

// Tiện ích băm và kiểm tra mật khẩu bằng BCrypt (jBCrypt sinh dạng $2a$)
public final class PasswordUtil {

    private static final int COST = 12;

    private PasswordUtil() {
    }

    // Băm mật khẩu thô
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) {
            throw new IllegalArgumentException("Mật khẩu không được null");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(COST));
    }

    // So khớp mật khẩu thô với mã băm trong CSDL
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // Chuỗi trong CSDL không phải mã băm BCrypt hợp lệ
            return false;
        }
    }

    // Sinh mã băm cho dữ liệu mẫu: java ... PasswordUtil [matKhau]
    public static void main(String[] args) {
        String raw = (args.length > 0) ? args[0] : "123456";
        String hash = hashPassword(raw);
        System.out.println("HASH=" + hash);
        System.out.println("PREFIX_2A=" + hash.startsWith("$2a$"));
        System.out.println("LENGTH=" + hash.length());
        System.out.println("MATCH_DUNG=" + checkPassword(raw, hash));
        System.out.println("MATCH_SAI=" + checkPassword(raw + "x", hash));
    }
}
