package com.coretech.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

// Quản lý vòng đời EntityManagerFactory (JPA/Hibernate 6) và nạp cấu hình từ db.properties
public final class JPAUtil {

    private static final String PERSISTENCE_UNIT_NAME = "CoreTechPU";
    private static volatile EntityManagerFactory emf;

    private JPAUtil() {
    }

    // Khởi tạo lazy an toàn đa luồng khi cần dùng EntityManagerFactory
    private static EntityManagerFactory getEntityManagerFactory() {
        EntityManagerFactory factory = emf;
        if (factory == null || !factory.isOpen()) {
            synchronized (JPAUtil.class) {
                factory = emf;
                if (factory == null || !factory.isOpen()) {
                    emf = buildEntityManagerFactory();
                    factory = emf;
                }
            }
        }
        return factory;
    }

    private static EntityManagerFactory buildEntityManagerFactory() {
        Properties dbProps = new Properties();
        try (InputStream input = JPAUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (input == null) {
                throw new IllegalStateException("Không tìm thấy file cấu hình db.properties trong classpath");
            }
            dbProps.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Không thể đọc file cấu hình db.properties", e);
        }

        Map<String, Object> jpaProps = new HashMap<>();
        jpaProps.put("jakarta.persistence.jdbc.driver",
                dbProps.getProperty("db.driver", "com.microsoft.sqlserver.jdbc.SQLServerDriver"));
        jpaProps.put("jakarta.persistence.jdbc.url", dbProps.getProperty("db.url"));
        jpaProps.put("jakarta.persistence.jdbc.user", dbProps.getProperty("db.user"));
        jpaProps.put("jakarta.persistence.jdbc.password", dbProps.getProperty("db.password"));

        return Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME, jpaProps);
    }

    // Tạo mới một EntityManager cho mỗi thao tác/request
    public static EntityManager getEntityManager() {
        return getEntityManagerFactory().createEntityManager();
    }

    // Kiểm tra EntityManagerFactory đang mở hay chưa
    public static boolean isOpen() {
        EntityManagerFactory factory = emf;
        return factory != null && factory.isOpen();
    }

    // Đóng EntityManagerFactory sạch sẽ khi dừng hoặc redeploy server
    public static synchronized void shutdown() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
        emf = null;
    }
}
