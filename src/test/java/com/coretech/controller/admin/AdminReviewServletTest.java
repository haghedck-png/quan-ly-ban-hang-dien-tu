package com.coretech.controller.admin;

import com.coretech.dao.ReviewDAO;
import com.coretech.entity.Review;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AdminReviewServletTest {

    private User user(int id, String role) {
        return new User(id, 1, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_nonAdmin403_adminGetVaDeleteThanhCong() throws Exception {
        StubReviewDAO dao = new StubReviewDAO();

        // Guest -> 302
        Harness hGuest = new Harness(Map.of(), null);
        new AdminReviewServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // Non-ADMIN -> 403
        for (String role : new String[]{"CUSTOMER", "SALES", "WAREHOUSE", "TECHNICAL"}) {
            Map<String, Object> sess = new HashMap<>();
            sess.put("currentUser", user(2, role));
            Harness hGet = new Harness(Map.of(), sess);
            new AdminReviewServlet(dao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get());

            Harness hPost = new Harness(Map.of("action", "delete", "reviewId", "1"), sess);
            new AdminReviewServlet(dao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get());
            assertFalse(dao.deleteCalled);
        }

        // ADMIN GET -> 200 forward reviews.jsp
        Map<String, Object> adminSess = new HashMap<>();
        adminSess.put("currentUser", user(1, "ADMIN"));
        Harness hAdminGet = new Harness(Map.of("rating", "5", "keyword", "iPhone"), adminSess);
        new AdminReviewServlet(dao).doGet(hAdminGet.request, hAdminGet.response);
        assertEquals("/WEB-INF/views/admin/reviews.jsp", hAdminGet.forwardedTo.get());
        assertEquals(5, dao.lastRatingFilter);
        assertEquals("iPhone", dao.lastKeyword);

        // ADMIN POST delete -> PRG + flash success
        Harness hAdminDel = new Harness(Map.of("action", "delete", "reviewId", "12"), adminSess);
        new AdminReviewServlet(dao).doPost(hAdminDel.request, hAdminDel.response);
        assertEquals("/QLBHDT/admin/reviews", hAdminDel.redirectedTo.get());
        assertTrue(dao.deleteCalled);
        assertEquals(12, dao.lastDeletedId);
        assertNotNull(adminSess.get(AdminReviewServlet.SESSION_FLASH_SUCCESS_KEY));
    }

    private static class StubReviewDAO extends ReviewDAO {
        Integer lastRatingFilter;
        String lastKeyword;
        boolean deleteCalled;
        int lastDeletedId;

        @Override
        public List<Review> findAllForAdmin(Integer ratingFilter, String keyword) {
            lastRatingFilter = ratingFilter;
            lastKeyword = keyword;
            Review r = new Review(1, 5, 1, 5, "Tốt", LocalDateTime.now(), "Nguyễn Văn An");
            r.setProductName("iPhone 15");
            return List.of(r);
        }

        @Override
        public boolean deleteReview(int reviewId) {
            deleteCalled = true;
            lastDeletedId = reviewId;
            return true;
        }
    }

    private static class Harness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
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
                            case "getAttribute": return reqAttrs.get(args[0]);
                            case "setAttribute": reqAttrs.put((String) args[0], args[1]); return null;
                            case "getRequestDispatcher":
                                String target = (String) args[0];
                                return (RequestDispatcher) Proxy.newProxyInstance(
                                        RequestDispatcher.class.getClassLoader(),
                                        new Class<?>[]{RequestDispatcher.class},
                                        (dp, dm, da) -> {
                                            if ("forward".equals(dm.getName())) {
                                                forwardedTo.set(target);
                                            }
                                            return null;
                                        });
                            default: return null;
                        }
                    });
            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "sendRedirect": redirectedTo.set((String) args[0]); return null;
                            case "setStatus": status.set((Integer) args[0]); return null;
                            default: return null;
                        }
                    });
        }
    }
}
