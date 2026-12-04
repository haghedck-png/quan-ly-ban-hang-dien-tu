package com.coretech.controller;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho HomeServlet (nạp danh mục gốc, sản phẩm nổi bật và xử lý lỗi JPA)
class HomeServletTest {

    @Test
    void doGet_thanhCong_napDanhMucGocVaSanPhamNoiBat() throws Exception {
        StubCategoryDAO cDao = new StubCategoryDAO();
        StubProductDAO pDao = new StubProductDAO();
        ServletHarness h = new ServletHarness();

        new HomeServlet(cDao, pDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/home.jsp", h.forwardedTo.get());
        assertEquals(8, pDao.lastFeaturedLimit);
        assertEquals(2, ((List<?>) h.reqAttrs.get("rootCategories")).size());
        assertEquals(1, ((List<?>) h.reqAttrs.get("featuredProducts")).size());
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doGet_loiJPA_khongVang500VaTraDanhSachRong() throws Exception {
        StubCategoryDAO cDao = new StubCategoryDAO();
        StubProductDAO pDao = new StubProductDAO();
        pDao.throwOnRead = new PersistenceException("Simulated DB failure");
        ServletHarness h = new ServletHarness();

        assertDoesNotThrow(() -> new HomeServlet(cDao, pDao).doGet(h.request, h.response));

        assertEquals("/WEB-INF/views/client/home.jsp", h.forwardedTo.get());
        assertEquals(List.of(), h.reqAttrs.get("rootCategories"));
        assertEquals(List.of(), h.reqAttrs.get("featuredProducts"));
        assertNotNull(h.reqAttrs.get("error"));
    }

    private static class StubCategoryDAO extends CategoryDAO {
        @Override
        public List<Category> findRootCategories() {
            return List.of(
                    new Category(1, null, "Điện thoại"),
                    new Category(2, null, "Laptop")
            );
        }
    }

    private static class StubProductDAO extends ProductDAO {
        int lastFeaturedLimit;
        RuntimeException throwOnRead;

        @Override
        public List<Product> findFeaturedPublicProducts(int limit) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            this.lastFeaturedLimit = limit;
            Product p = new Product(1, 1, "iPhone 15 128GB", "Chip A16", new BigDecimal("22000000"), 20, true);
            p.setCategoryName("Điện thoại");
            return List.of(p);
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness() {
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        if ("setAttribute".equals(method.getName())) {
                            reqAttrs.put((String) args[0], args[1]);
                            return null;
                        }
                        if ("getAttribute".equals(method.getName())) {
                            return reqAttrs.get(args[0]);
                        }
                        if ("getRequestDispatcher".equals(method.getName())) {
                            String target = (String) args[0];
                            return Proxy.newProxyInstance(
                                    RequestDispatcher.class.getClassLoader(),
                                    new Class<?>[]{RequestDispatcher.class},
                                    (dp, dm, da) -> {
                                        if ("forward".equals(dm.getName())) {
                                            forwardedTo.set(target);
                                        }
                                        return null;
                                    });
                        }
                        return null;
                    });

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> null);
        }
    }
}
