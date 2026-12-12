package com.coretech.controller;

import com.coretech.dao.ReviewDAO;
import com.coretech.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ReviewServletTest {

    private User customer(int id) {
        return new User(id, 5, "khach01", null, "Nguyễn Văn An", "an@gmail.com", "0911000001", true, "CUSTOMER");
    }

    @Test
    void doPost_chuaDangNhap_redirectLogin() throws Exception {
        StubReviewDAO dao = new StubReviewDAO();
        Harness h = new Harness(Map.of("productId", "8", "rating", "5", "comment", "Tốt"), null);
        new ReviewServlet(dao).doPost(h.request, h.response);
        assertEquals("/QLBHDT/login?error=login_required", h.redirectedTo.get());
        assertFalse(dao.createCalled);
    }

    @Test
    void doPost_hopLeVaValidateLoi_prgVeProductDetailReviews() throws Exception {
        StubReviewDAO dao = new StubReviewDAO();
        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5));

        // 1. Gửi đánh giá hợp lệ (bỏ qua customerId giả mạo nếu có)
        Harness hOk = new Harness(Map.of("productId", "8", "rating", "5", "comment", "Rất tốt", "customerId", "999"), session);
        new ReviewServlet(dao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/product-detail?id=8#reviews", hOk.redirectedTo.get());
        assertTrue(dao.createCalled);
        assertEquals(5, dao.lastCustomerId);
        assertEquals(8, dao.lastProductId);
        assertEquals(5, dao.lastRating);
        assertNotNull(session.get(ReviewServlet.SESSION_FLASH_SUCCESS_KEY));

        // 2. Rating ngoài 1..5 -> chặn, flash error
        dao.createCalled = false;
        session.remove(ReviewServlet.SESSION_FLASH_ERROR_KEY);
        Harness hBadRating = new Harness(Map.of("productId", "8", "rating", "6", "comment", "Ok"), session);
        new ReviewServlet(dao).doPost(hBadRating.request, hBadRating.response);
        assertEquals("/QLBHDT/product-detail?id=8#reviews", hBadRating.redirectedTo.get());
        assertFalse(dao.createCalled);
        assertNotNull(session.get(ReviewServlet.SESSION_FLASH_ERROR_KEY));

        // 3. Business error (chưa mua hoặc đánh giá trùng) -> flash error
        dao.throwOnCreate = new ReviewDAO.ReviewBusinessException("Bạn đã gửi đánh giá cho sản phẩm này rồi.");
        session.remove(ReviewServlet.SESSION_FLASH_ERROR_KEY);
        Harness hDup = new Harness(Map.of("productId", "8", "rating", "4", "comment", "Lần 2"), session);
        new ReviewServlet(dao).doPost(hDup.request, hDup.response);
        assertEquals("/QLBHDT/product-detail?id=8#reviews", hDup.redirectedTo.get());
        assertEquals("Bạn đã gửi đánh giá cho sản phẩm này rồi.", session.get(ReviewServlet.SESSION_FLASH_ERROR_KEY));
    }

    private static class StubReviewDAO extends ReviewDAO {
        boolean createCalled;
        int lastCustomerId;
        int lastProductId;
        int lastRating;
        RuntimeException throwOnCreate;

        @Override
        public int createReview(int customerId, int productId, int rating, String comment) {
            createCalled = true;
            lastCustomerId = customerId;
            lastProductId = productId;
            lastRating = rating;
            if (throwOnCreate != null) {
                throw throwOnCreate;
            }
            return 99;
        }
    }

    private static class Harness {
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final HttpServletRequest request;
        final HttpServletResponse response;

        Harness(Map<String, String> params, Map<String, Object> sessionAttrs) {
            HttpSession session = sessionAttrs == null ? null : (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getAttribute": return sessionAttrs.get(args[0]);
                            case "setAttribute": sessionAttrs.put((String) args[0], args[1]); return null;
                            case "removeAttribute": sessionAttrs.remove(args[0]); return null;
                            default: return null;
                        }
                    });
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getParameter": return params.get(args[0]);
                            case "getContextPath": return "/QLBHDT";
                            case "getSession": return session;
                            default: return null;
                        }
                    });
            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        if ("sendRedirect".equals(method.getName())) {
                            redirectedTo.set((String) args[0]);
                        }
                        return null;
                    });
        }
    }
}
