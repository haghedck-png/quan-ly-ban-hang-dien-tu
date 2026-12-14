package com.coretech.controller.staff;

import com.coretech.dao.ConsultationDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.ConsultationRequest;
import com.coretech.entity.Product;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class StaffConsultationServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 2, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_customerWarehouseTechnical403_salesAdmin200() throws Exception {
        StubConsultationDAO cDao = new StubConsultationDAO();
        StubProductDAO pDao = new StubProductDAO();
        StaffConsultationServlet servlet = new StaffConsultationServlet(cDao, pDao);

        ServletHarness guest = new ServletHarness(Map.of(), new HashMap<>());
        servlet.doGet(guest.request, guest.response);
        assertEquals("/QLBHDT/login?error=login_required", guest.redirectedTo.get());

        for (String role : new String[]{"CUSTOMER", "WAREHOUSE", "TECHNICAL"}) {
            ServletHarness getH = new ServletHarness(Map.of(), sessionWith(userWithRole(9, role)));
            servlet.doGet(getH.request, getH.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, getH.status.get(), role + " phải bị 403 ở GET");
            assertEquals("/WEB-INF/views/common/403.jsp", getH.forwardedTo.get());

            ServletHarness postH = new ServletHarness(
                    Map.of("action", "reply", "requestId", "1", "recommendation", "Test"),
                    sessionWith(userWithRole(9, role)));
            servlet.doPost(postH.request, postH.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, postH.status.get(), role + " phải bị 403 ở POST");
            assertFalse(cDao.replyCalled);
        }

        for (String role : new String[]{"SALES", "ADMIN"}) {
            ServletHarness ok = new ServletHarness(Map.of("status", "PENDING"), sessionWith(userWithRole(2, role)));
            servlet.doGet(ok.request, ok.response);
            assertEquals(200, ok.status.get());
            assertEquals("/WEB-INF/views/staff/consultations.jsp", ok.forwardedTo.get());
        }

        ServletHarness replyPost = new ServletHarness(
                Map.of("action", "reply", "requestId", "3", "recommendation", "- CPU i5 | 3.500.000 ₫", "returnStatus", "PENDING"),
                sessionWith(userWithRole(2, "SALES")));
        servlet.doPost(replyPost.request, replyPost.response);
        assertTrue(cDao.replyCalled);
        assertEquals(2, cDao.lastStaffId);
        assertEquals("/QLBHDT/staff/consultations?status=PENDING", replyPost.redirectedTo.get());
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> s = new HashMap<>();
        s.put("currentUser", user);
        return s;
    }

    private static class StubConsultationDAO extends ConsultationDAO {
        boolean replyCalled;
        int lastStaffId;

        @Override
        public Map<String, Long> countByStatus() {
            return Map.of("ALL", 0L, "PENDING", 0L, "ANSWERED", 0L, "CLOSED", 0L);
        }

        @Override
        public List<ConsultationRequest> findAll(String statusFilter) {
            return Collections.emptyList();
        }

        @Override
        public boolean reply(int requestId, int staffId, String recommendation) {
            this.replyCalled = true;
            this.lastStaffId = staffId;
            return true;
        }
    }

    private static class StubProductDAO extends ProductDAO {
        @Override
        public List<Product> findFiltered(String keyword, Integer categoryId, String status, int page, int pageSize) {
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
