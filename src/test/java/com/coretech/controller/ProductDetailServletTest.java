package com.coretech.controller;

import com.coretech.dao.ProductDAO;
import com.coretech.dao.ReviewDAO;
import com.coretech.entity.Product;
import com.coretech.entity.Review;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho ProductDetailServlet (chi tiết sản phẩm, đánh giá, 404 sản phẩm ngừng bán/sai ID và lỗi JPA)
class ProductDetailServletTest {

    @Test
    void doGet_sanPhamHopLe_napChiTietDanhGiaVaSanPhamLienQuan() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubReviewDAO rDao = new StubReviewDAO();
        Product iphone = new Product(1, 1, "iPhone 15 128GB", "Chip A16", new BigDecimal("22000000"), 20, true);
        iphone.setCategoryName("Điện thoại");
        pDao.byId.put(1, iphone);
        rDao.reviews.add(new Review(1, 5, 1, 5, "Máy chạy mượt", LocalDateTime.of(2026, 10, 10, 0, 0), "Nguyễn Văn An"));
        rDao.avgRating = 5.0;

        ServletHarness h = new ServletHarness(Map.of("id", "1"));
        new ProductDetailServlet(pDao, rDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/product-detail.jsp", h.forwardedTo.get());
        assertEquals(200, h.status.get());
        assertEquals(false, h.reqAttrs.get("notFound"));
        assertSame(iphone, h.reqAttrs.get("product"));
        assertEquals(1, h.reqAttrs.get("reviewCount"));
        assertEquals(5.0, (Double) h.reqAttrs.get("averageRating"), 0.001);
        @SuppressWarnings("unchecked")
        Map<Integer, String> dates = (Map<Integer, String>) h.reqAttrs.get("reviewDates");
        assertEquals("10/10/2026", dates.get(1));
        assertEquals(1, ((List<?>) h.reqAttrs.get("relatedProducts")).size());
    }

    @Test
    void doGet_idKhongHopLeHoacSanPhamNgungBan_tra404ThanThien() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubReviewDAO rDao = new StubReviewDAO();

        // Thiếu ID
        ServletHarness hEmpty = new ServletHarness(Map.of());
        new ProductDetailServlet(pDao, rDao).doGet(hEmpty.request, hEmpty.response);
        assertEquals(404, hEmpty.status.get());
        assertEquals(true, hEmpty.reqAttrs.get("notFound"));
        assertEquals("Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.", hEmpty.reqAttrs.get("error"));

        // ID sai định dạng
        ServletHarness hBad = new ServletHarness(Map.of("id", "abc"));
        new ProductDetailServlet(pDao, rDao).doGet(hBad.request, hBad.response);
        assertEquals(404, hBad.status.get());
        assertEquals(true, hBad.reqAttrs.get("notFound"));

        // ID 12 ngừng bán (findPublicById trả null)
        ServletHarness hHidden = new ServletHarness(Map.of("id", "12"));
        new ProductDetailServlet(pDao, rDao).doGet(hHidden.request, hHidden.response);
        assertEquals(404, hHidden.status.get());
        assertEquals(true, hHidden.reqAttrs.get("notFound"));
        assertEquals("Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.", hHidden.reqAttrs.get("error"));

        // ID âm (-5) -> 404, không văng 500
        ServletHarness hNegative = new ServletHarness(Map.of("id", "-5"));
        assertDoesNotThrow(() -> new ProductDetailServlet(pDao, rDao).doGet(hNegative.request, hNegative.response));
        assertEquals(404, hNegative.status.get());
        assertEquals(true, hNegative.reqAttrs.get("notFound"));
    }

    @Test
    void doGet_sanPhamHopLeKhongCoDanhGia_traVeReviewCount0VaAverage0() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubReviewDAO rDao = new StubReviewDAO();
        Product camera = new Product(11, 6, "Camera Imou Ranger 2MP", "1080P | Wifi", new BigDecimal("650000"), 18, true);
        camera.setCategoryName("Camera");
        pDao.byId.put(11, camera);

        ServletHarness h = new ServletHarness(Map.of("id", "11"));
        new ProductDetailServlet(pDao, rDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/product-detail.jsp", h.forwardedTo.get());
        assertEquals(200, h.status.get());
        assertEquals(false, h.reqAttrs.get("notFound"));
        assertSame(camera, h.reqAttrs.get("product"));
        assertEquals(0, h.reqAttrs.get("reviewCount"));
        assertEquals(0.0, (Double) h.reqAttrs.get("averageRating"), 0.001);
        assertEquals(List.of(), h.reqAttrs.get("reviews"));
    }

    @Test
    void doGet_loiJPA_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubReviewDAO rDao = new StubReviewDAO();
        pDao.throwOnRead = new PersistenceException("Simulated DB error");

        ServletHarness h = new ServletHarness(Map.of("id", "1"));
        assertDoesNotThrow(() -> new ProductDetailServlet(pDao, rDao).doGet(h.request, h.response));

        assertEquals("/WEB-INF/views/client/product-detail.jsp", h.forwardedTo.get());
        assertEquals("Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.", h.reqAttrs.get("error"));
        assertNull(h.reqAttrs.get("product"));
    }

    private static class StubProductDAO extends ProductDAO {
        final Map<Integer, Product> byId = new HashMap<>();
        RuntimeException throwOnRead;

        @Override
        public Product findPublicById(int productId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(productId);
        }

        @Override
        public List<Product> findRelatedPublicProducts(int categoryId, int excludeProductId, int limit) {
            Product rel = new Product(2, 1, "Samsung Galaxy S24", "Snapdragon 8 Gen 3", new BigDecimal("19000000"), 15, true);
            rel.setCategoryName("Điện thoại");
            return List.of(rel);
        }
    }

    private static class StubReviewDAO extends ReviewDAO {
        final java.util.List<Review> reviews = new java.util.ArrayList<>();
        double avgRating;

        @Override
        public List<Review> findByProductId(int productId) {
            return reviews;
        }

        @Override
        public double getAverageRatingByProductId(int productId) {
            return avgRating;
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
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
                    (proxy, method, args) -> {
                        if ("setStatus".equals(method.getName())) {
                            status.set((Integer) args[0]);
                        }
                        return null;
                    });
        }
    }
}
