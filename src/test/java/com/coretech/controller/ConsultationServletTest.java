package com.coretech.controller;

import com.coretech.dao.ConsultationDAO;
import com.coretech.entity.ConsultationRequest;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ConsultationServletTest {

    private User customerUser(int id) {
        return new User(id, 5, "khach01", null, "Nguyễn Văn An", null, null, true, "CUSTOMER");
    }

    @Test
    void rbac_guestRedirect302() throws Exception {
        StubConsultationDAO dao = new StubConsultationDAO();
        ConsultationServlet servlet = new ConsultationServlet(dao);

        ServletHarness gGet = new ServletHarness(Map.of(), new HashMap<>());
        servlet.doGet(gGet.request, gGet.response);
        assertEquals("/QLBHDT/login?error=login_required", gGet.redirectedTo.get());

        ServletHarness gPost = new ServletHarness(Map.of("action", "create"), new HashMap<>());
        servlet.doPost(gPost.request, gPost.response);
        assertEquals("/QLBHDT/login?error=login_required", gPost.redirectedTo.get());
        assertFalse(dao.createCalled);
    }

    @Test
    void parseBudgetVaCreatePost_layCustomerIdTuSession() throws Exception {
        assertEquals(new BigDecimal("25000000"), ConsultationServlet.parseBudget("25.000.000"));
        assertEquals(new BigDecimal("15000000"), ConsultationServlet.parseBudget("15,000,000 ₫"));
        assertNull(ConsultationServlet.parseBudget("abc"));

        StubConsultationDAO dao = new StubConsultationDAO();
        ConsultationServlet servlet = new ConsultationServlet(dao);

        Map<String, Object> sess = new HashMap<>();
        sess.put("currentUser", customerUser(5));
        ServletHarness post = new ServletHarness(
                Map.of("action", "create", "purpose", "Gaming", "budget", "25.000.000", "note", "Build PC 2K"),
                sess);
        servlet.doPost(post.request, post.response);

        assertTrue(dao.createCalled);
        assertEquals(5, dao.lastCustomerId);
        assertEquals(new BigDecimal("25000000"), dao.lastBudget);
        assertEquals("/QLBHDT/consultations?message=created", post.redirectedTo.get());
    }

    private static class StubConsultationDAO extends ConsultationDAO {
        boolean createCalled;
        int lastCustomerId;
        BigDecimal lastBudget;

        @Override
        public int create(int customerId, String purpose, BigDecimal budget, String note) {
            this.createCalled = true;
            this.lastCustomerId = customerId;
            this.lastBudget = budget;
            return 99;
        }

        @Override
        public List<ConsultationRequest> findByCustomerId(int customerId) {
            return Collections.emptyList();
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, String> params, Map<String, Object> sessionAttrs) {
            HttpSession session = sessionAttrs.isEmpty() ? null : (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        if ("getAttribute".equals(method.getName())) return sessionAttrs.get(args[0]);
                        if ("setAttribute".equals(method.getName())) { sessionAttrs.put((String) args[0], args[1]); return null; }
                        if ("removeAttribute".equals(method.getName())) { sessionAttrs.remove(args[0]); return null; }
                        return null;
                    });
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getParameter": return params.get(args[0]);
                            case "getContextPath": return "/QLBHDT";
                            case "getSession": return session;
                            case "setAttribute": reqAttrs.put((String) args[0], args[1]); return null;
                            case "getAttribute": return reqAttrs.get(args[0]);
                            case "getRequestDispatcher":
                                String path = (String) args[0];
                                return (RequestDispatcher) Proxy.newProxyInstance(
                                        RequestDispatcher.class.getClassLoader(),
                                        new Class<?>[]{RequestDispatcher.class},
                                        (dp, dm, da) -> {
                                            if ("forward".equals(dm.getName())) forwardedTo.set(path);
                                            return null;
                                        });
                            default: return null;
                        }
                    });
            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        if ("sendRedirect".equals(method.getName())) {
                            status.set(302);
                            redirectedTo.set((String) args[0]);
                        } else if ("setStatus".equals(method.getName())) {
                            status.set((Integer) args[0]);
                        }
                        return null;
                    });
        }
    }
}
