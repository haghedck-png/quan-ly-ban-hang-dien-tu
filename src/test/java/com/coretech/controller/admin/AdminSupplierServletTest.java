package com.coretech.controller.admin;

import com.coretech.dao.SupplierDAO;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AdminSupplierServletTest {

    private User user(int id, String role) {
        return new User(id, 1, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_warehouseSalesCustomer403_adminCrudThanhCong() throws Exception {
        StubSupplierDAO dao = new StubSupplierDAO();

        // Guest -> 302
        Harness hGuest = new Harness(Map.of(), null);
        new AdminSupplierServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // WAREHOUSE, SALES, TECHNICAL, CUSTOMER -> 403
        for (String role : new String[]{"WAREHOUSE", "SALES", "TECHNICAL", "CUSTOMER"}) {
            Map<String, Object> sess = new HashMap<>();
            sess.put("currentUser", user(3, role));
            Harness hGet = new Harness(Map.of(), sess);
            new AdminSupplierServlet(dao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get(), role + " phải bị 403 GET /admin/suppliers");

            Harness hPost = new Harness(Map.of("action", "create", "supplierName", "Hack"), sess);
            new AdminSupplierServlet(dao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get(), role + " phải bị 403 POST /admin/suppliers");
            assertFalse(dao.createCalled);
        }

        // ADMIN GET & POST create/delete
        Map<String, Object> adminSess = new HashMap<>();
        adminSess.put("currentUser", user(1, "ADMIN"));
        Harness hGetOk = new Harness(Map.of(), adminSess);
        new AdminSupplierServlet(dao).doGet(hGetOk.request, hGetOk.response);
        assertEquals("/WEB-INF/views/admin/suppliers.jsp", hGetOk.forwardedTo.get());

        Harness hCreate = new Harness(Map.of(
                "action", "create", "supplierName", "NCC Mới", "contactInfo", "0909", "debtAmount", "100000"), adminSess);
        new AdminSupplierServlet(dao).doPost(hCreate.request, hCreate.response);
        assertEquals("/QLBHDT/admin/suppliers", hCreate.redirectedTo.get());
        assertTrue(dao.createCalled);
        assertNotNull(adminSess.get(AdminSupplierServlet.SESSION_FLASH_SUCCESS_KEY));
    }

    private static class StubSupplierDAO extends SupplierDAO {
        boolean createCalled;

        @Override
        public List<Supplier> findAll(String keyword) {
            return List.of(new Supplier(1, "NCC ABC", "028", BigDecimal.ZERO));
        }

        @Override
        public int create(String supplierName, String contactInfo, BigDecimal debtAmount) {
            createCalled = true;
            return 9;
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
