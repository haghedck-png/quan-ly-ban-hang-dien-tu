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

// Kiểm thử đơn vị cho ProductCatalogServlet (lọc, sắp xếp whitelist, phân trang, chống tràn offset và lỗi JPA)
class ProductCatalogServletTest {

    @Test
    void doGet_locDanhMucSapXepVaKepTrang() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.totalCount = 11L;

        ServletHarness h = new ServletHarness(Map.of(
                "keyword", "  RTX ",
                "categoryId", "2",
                "sort", "price_asc",
                "page", "99"
        ));

        new ProductCatalogServlet(pDao, cDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/products.jsp", h.forwardedTo.get());
        assertEquals("RTX", h.reqAttrs.get("filterKeyword"));
        assertEquals("2", h.reqAttrs.get("filterCategoryId"));
        assertEquals("price_asc", h.reqAttrs.get("filterSort"));
        assertEquals(11L, h.reqAttrs.get("totalItems"));
        assertEquals(2, h.reqAttrs.get("totalPages"));
        assertEquals(2, h.reqAttrs.get("currentPage"));
        assertEquals(2, pDao.lastPage);
        assertEquals(8, pDao.lastPageSize);
        assertEquals("price_asc", pDao.lastSort);
        assertNotNull(h.reqAttrs.get("selectedCategory"));
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doGet_thamSoSortVaCategoryIdKhongHopLe_duocChuanHoaAnToan() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.totalCount = 5L;

        ServletHarness h = new ServletHarness(Map.of(
                "categoryId", "abc",
                "sort", "price; DROP TABLE Products--",
                "page", "-5"
        ));

        new ProductCatalogServlet(pDao, cDao).doGet(h.request, h.response);

        assertEquals("", h.reqAttrs.get("filterCategoryId"));
        assertEquals("newest", h.reqAttrs.get("filterSort"));
        assertEquals("newest", pDao.lastSort);
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertNull(pDao.lastCategoryId);
    }

    @Test
    void doGet_totalItemsBang0VaPageLon_khongGoiFindPublicProducts() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.totalCount = 0L;

        ServletHarness h = new ServletHarness(Map.of(
                "keyword", "khong_ton_tai",
                "page", "2147483647"
        ));

        new ProductCatalogServlet(pDao, cDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/products.jsp", h.forwardedTo.get());
        assertFalse(pDao.findCalled, "Khi totalItems == 0 không được gọi findPublicProducts");
        assertEquals(0L, h.reqAttrs.get("totalItems"));
        assertEquals(0, h.reqAttrs.get("totalPages"));
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertEquals(List.of(), h.reqAttrs.get("products"));
        assertNull(h.reqAttrs.get("error"));
    }

    @Test
    void doGet_keywordDaiHon100KyTu_duocCatGonConDung100KyTu() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.totalCount = 1L;
        String longKeyword = "K".repeat(150);

        ServletHarness h = new ServletHarness(Map.of("keyword", "   " + longKeyword + "   "));
        new ProductCatalogServlet(pDao, cDao).doGet(h.request, h.response);

        String expected = "K".repeat(100);
        assertEquals(expected, h.reqAttrs.get("filterKeyword"));
        assertEquals(100, ((String) h.reqAttrs.get("filterKeyword")).length());
        assertEquals(expected, pDao.lastCountKeyword);
        assertEquals(expected, pDao.lastFindKeyword);
    }

    @Test
    void doGet_loiJPA_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        pDao.throwOnRead = new PersistenceException("Simulated DB down");
        ServletHarness h = new ServletHarness(Map.of());

        assertDoesNotThrow(() -> new ProductCatalogServlet(pDao, cDao).doGet(h.request, h.response));

        assertEquals("/WEB-INF/views/client/products.jsp", h.forwardedTo.get());
        assertEquals(List.of(), h.reqAttrs.get("products"));
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", h.reqAttrs.get("error"));
    }

    private static class StubProductDAO extends ProductDAO {
        long totalCount;
        boolean findCalled;
        String lastCountKeyword;
        String lastFindKeyword;
        Integer lastCategoryId;
        String lastSort;
        int lastPage;
        int lastPageSize;
        RuntimeException throwOnRead;

        @Override
        public long countPublicProducts(String keyword, Integer categoryId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            this.lastCountKeyword = keyword;
            this.lastCategoryId = categoryId;
            return totalCount;
        }

        @Override
        public List<Product> findPublicProducts(String keyword, Integer categoryId, String sortBy, int page, int pageSize) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            this.findCalled = true;
            this.lastFindKeyword = keyword;
            this.lastCategoryId = categoryId;
            this.lastSort = sortBy;
            this.lastPage = page;
            this.lastPageSize = pageSize;
            Product p = new Product(4, 9, "Lenovo LOQ 15IRH8", "RTX 3050", new BigDecimal("25890000"), 5, true);
            p.setCategoryName("Laptop gaming");
            return List.of(p);
        }
    }

    private static class StubCategoryDAO extends CategoryDAO {
        @Override
        public List<Category> findAll() {
            return List.of(
                    new Category(2, null, "Laptop"),
                    new Category(9, 2, "Laptop gaming")
            );
        }

        @Override
        public Category findById(int categoryId) {
            return categoryId == 2 ? new Category(2, null, "Laptop") : null;
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, String> params) {
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getParameter":
                                return params.get(args[0]);
                            case "setAttribute":
                                reqAttrs.put((String) args[0], args[1]);
                                return null;
                            case "getAttribute":
                                return reqAttrs.get(args[0]);
                            case "getRequestDispatcher":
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
                            default:
                                return null;
                        }
                    });

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> null);
        }
    }
}
