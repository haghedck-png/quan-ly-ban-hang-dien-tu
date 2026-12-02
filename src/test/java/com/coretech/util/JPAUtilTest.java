package com.coretech.util;

import com.coretech.entity.Category;
import com.coretech.entity.Role;
import com.coretech.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử kết nối JPA (Hibernate 6) chỉ đọc tới CSDL QLBHDTnew
class JPAUtilTest {

    @AfterAll
    static void tearDown() {
        JPAUtil.shutdown();
        assertFalse(JPAUtil.isOpen(), "EntityManagerFactory phải đóng sau shutdown()");
    }

    @Test
    void truyVanJPQL_docDu5RolesCoAdminVaCustomer() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            assertTrue(JPAUtil.isOpen());
            Long count = em.createQuery("SELECT COUNT(r) FROM Role r", Long.class).getSingleResult();
            assertEquals(5L, count);

            List<String> roleNames = em.createQuery("SELECT r.roleName FROM Role r", String.class).getResultList();
            assertTrue(roleNames.contains("ADMIN"));
            assertTrue(roleNames.contains("CUSTOMER"));
        } finally {
            em.close();
        }
    }

    @Test
    void truyVanJPQL_docDu7UsersVaAdminKhopQuanHeRole() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery("SELECT COUNT(u) FROM User u", Long.class).getSingleResult();
            assertEquals(7L, count);

            User admin = em.createQuery(
                            "SELECT u FROM User u JOIN FETCH u.role WHERE u.username = :username",
                            User.class)
                    .setParameter("username", "admin")
                    .getSingleResult();

            assertNotNull(admin);
            assertEquals(1, admin.getUserId());
            assertEquals(1, admin.getRoleId());
            assertTrue(admin.isIsActive());
            assertNotNull(admin.getRole());
            assertEquals("ADMIN", admin.getRole().getRoleName());
        } finally {
            em.close();
        }
    }

    @Test
    void truyVanJPQL_docDu12CategoriesVaKhopChaCon() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long count = em.createQuery("SELECT COUNT(c) FROM Category c", Long.class).getSingleResult();
            assertEquals(12L, count);

            Category laptop = em.find(Category.class, 2);
            assertNotNull(laptop);
            assertEquals("Laptop", laptop.getCategoryName());
            assertNull(laptop.getParentId());

            Category child = em.createQuery(
                            "SELECT c FROM Category c JOIN FETCH c.parent WHERE c.categoryId = :id",
                            Category.class)
                    .setParameter("id", 8)
                    .getSingleResult();
            assertNotNull(child);
            assertEquals(2, child.getParentId());
            assertNotNull(child.getParent());
            assertEquals("Laptop", child.getParent().getCategoryName());
        } finally {
            em.close();
        }
    }
}
