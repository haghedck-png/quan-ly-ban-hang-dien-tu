package com.coretech.util;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static String url;
    private static String user;
    private static String password;

    static {
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            Properties prop = new Properties();
            if (input == null) {
                throw new RuntimeException("Khong tim thay file cau hinh db.properties trong classpath (resources)");
            }
            prop.load(input);

            String driver = prop.getProperty("db.driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver");
            Class.forName(driver);

            url = prop.getProperty("db.url");
            user = prop.getProperty("db.user");
            password = prop.getProperty("db.password");
        } catch (Exception e) {
            System.err.println("Loi khoi tao DBConnection: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Loi khoi tao cau hinh ket noi CSDL", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    // Ham main kiem thu ket noi nhanh
    public static void main(String[] args) {
        System.out.println("Dang kiem tra ket noi toi CSDL QLBHDTnew...");
        try (Connection conn = getConnection()) {
            if (conn != null && !conn.isClosed()) {
                System.out.println("Ket noi thanh cong toi SQL Server: " + conn.getCatalog());
            }
        } catch (Exception e) {
            System.err.println("Ket noi that bai: " + e.getMessage());
        }
    }
}
