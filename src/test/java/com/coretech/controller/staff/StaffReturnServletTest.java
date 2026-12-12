package com.coretech.controller.staff;

import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class StaffReturnServletTest {

    private User user(int id, String role) {
        return new User(id, 2, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_technicalWarehouseCustomer403_salesVaAdmin200() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();

        Harness hGuest = new Harness(Map.of(), null);
        new StaffReturnServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        for (String deniedRole : new String[]{"CUSTOMER", "WAREHOUSE", "TECHNICAL"}) {
            Map<String, Object> sess = new HashMap<>();
            sess.put("currentUser", user(3, deniedRole));
            Harness hGet = new Harness(Map.of(), sess);
            new StaffReturnServlet(dao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get());

            Harness hPost = new Harness(Map.of("action", "escalate", "requestId", "2"), sess);
            new StaffReturnServlet(dao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get());
        }

        // SALES GET -> chỉ được lọc phạm vi RETURN_BASIC
        Map<String, Object> salesSess = new HashMap<>();
        salesSess.put("currentUser", user(2, "SALES"));
        Harness hSales = new Harness(Map.of("requestType", "RETURN_COMPLEX"), salesSess);
        new StaffReturnServlet(dao).doGet(hSales.request, hSales.response);
        assertEquals("/WEB-INF/views/staff/returns.jsp", hSales.forwardedTo.get());
        assertEquals(Set.of(WarrantyRequest.TYPE_RETURN_BASIC), Set.copyOf(dao.lastQueryTypes));
    }

    @Test
    void doPost_salesUpdateChiGioiHanReturnBasicVaEscalateDuoc_adminXuLyCa3Loai() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();

        // 1. SALES cập nhật trạng thái -> truyền allowedTypes = {RETURN_BASIC}
        Map<String, Object> salesSess = new HashMap<>();
        salesSess.put("currentUser", user(2, "SALES"));
        Harness hSalesUpd = new Harness(Map.of(
                "action", "update_status", "requestId", "2", "nextStatus", "PROCESSING",
                "resolutionNote", "Sales tiếp nhận"), salesSess);
        new StaffReturnServlet(dao).doPost(hSalesUpd.request, hSalesUpd.response);
        assertEquals("/QLBHDT/staff/returns?id=2&message=updated", hSalesUpd.redirectedTo.get());
        assertEquals(Set.of(WarrantyRequest.TYPE_RETURN_BASIC), Set.copyOf(dao.lastAllowedTypes));
        assertEquals(2, dao.lastStaffId);

        // 2. SALES escalate sang Admin
        Harness hEsc = new Harness(Map.of(
                "action", "escalate", "requestId", "2", "resolutionNote", "Khiếu nại phức tạp"), salesSess);
        new StaffReturnServlet(dao).doPost(hEsc.request, hEsc.response);
        assertEquals("/QLBHDT/staff/returns?message=escalated", hEsc.redirectedTo.get());
        assertTrue(dao.escalateCalled);
        assertEquals(2, dao.lastEscalateId);

        // 3. ADMIN xử lý toàn bộ 3 loại (bao gồm RETURN_COMPLEX)
        Map<String, Object> adminSess = new HashMap<>();
        adminSess.put("currentUser", user(1, "ADMIN"));
        Harness hAdminUpd = new Harness(Map.of(
                "action", "update_status", "requestId", "2", "nextStatus", "RETURNED",
                "resolutionNote", "Admin hoàn tất xử lý"), adminSess);
        new StaffReturnServlet(dao).doPost(hAdminUpd.request, hAdminUpd.response);
        assertEquals("/QLBHDT/staff/returns?id=2&message=updated", hAdminUpd.redirectedTo.get());
        assertEquals(WarrantyDAO.VALID_REQUEST_TYPES, Set.copyOf(dao.lastAllowedTypes));
        assertEquals(1, dao.lastStaffId);
    }

    private static class StubWarrantyDAO extends WarrantyDAO {
        Collection<String> lastQueryTypes;
        Collection<String> lastAllowedTypes;
        int lastStaffId;
        boolean escalateCalled;
        int lastEscalateId;

        @Override
        public Map<String, Long> countSummaryByTypes(Collection<String> allowedTypes) {
            return Map.of("ALL", 1L);
        }

        @Override
        public long countFilteredByTypes(String keyword, String status, Collection<String> allowedTypes) {
            lastQueryTypes = allowedTypes;
            return 0L;
        }

        @Override
        public List<WarrantyRequest> findFilteredByTypes(String keyword, String status,
                                                         Collection<String> allowedTypes, int page, int pageSize) {
            lastQueryTypes = allowedTypes;
            return List.of();
        }

        @Override
        public boolean updateStatus(int requestId, String nextStatus, int staffId,
                                    String resolutionNote, Collection<String> allowedRequestTypes) {
            lastStaffId = staffId;
            lastAllowedTypes = allowedRequestTypes;
            return true;
        }

        @Override
        public boolean escalateToAdmin(int requestId, int staffId, String note) {
            escalateCalled = true;
            lastEscalateId = requestId;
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
