package com.coretech.controller.staff;

import com.coretech.dao.ConsultationDAO;
import com.coretech.dao.OrderDAO;
import com.coretech.dao.WarehouseDAO;
import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.Order;
import com.coretech.entity.Product;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class StaffDashboardServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 2, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_customer403() throws Exception {
        StaffDashboardServlet servlet = new StaffDashboardServlet(
                new StubOrderDAO(), new StubWarehouseDAO(), new StubWarrantyDAO());

        ServletHarness guest = new ServletHarness(new HashMap<>());
        servlet.doGet(guest.request, guest.response);
        assertEquals("/QLBHDT/login?error=login_required", guest.redirectedTo.get());

        ServletHarness customer = new ServletHarness(sessionWith(userWithRole(9, "CUSTOMER")));
        servlet.doGet(customer.request, customer.response);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, customer.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", customer.forwardedTo.get());
    }

    @Test
    void doGet_loadsRoleSpecificKpisAndUrgentItems() throws Exception {
        StubOrderDAO oDao = new StubOrderDAO();
        StubWarehouseDAO whDao = new StubWarehouseDAO();
        StubWarrantyDAO wDao = new StubWarrantyDAO();
        StubConsultationDAO cDao = new StubConsultationDAO();
        StaffDashboardServlet servlet = new StaffDashboardServlet(oDao, whDao, wDao, cDao);

        // SALES
        ServletHarness sales = new ServletHarness(sessionWith(userWithRole(2, "SALES")));
        servlet.doGet(sales.request, sales.response);
        assertEquals("/WEB-INF/views/staff/dashboard.jsp", sales.forwardedTo.get());
        assertEquals(3L, sales.reqAttrs.get("salesPendingCount"));
        assertEquals(2L, sales.reqAttrs.get("salesBankUnpaidCount"));
        assertEquals(1L, sales.reqAttrs.get("salesOpenReturnBasicCount"));
        assertEquals(7L, sales.reqAttrs.get("salesCompletedMonthCount"));
        assertEquals(4L, sales.reqAttrs.get("salesPendingConsultationsCount"));
        assertFalse(((List<?>) sales.reqAttrs.get("urgentSalesOrders")).isEmpty());

        // WAREHOUSE
        ServletHarness wh = new ServletHarness(sessionWith(userWithRole(3, "WAREHOUSE")));
        servlet.doGet(wh.request, wh.response);
        assertEquals("/WEB-INF/views/staff/dashboard.jsp", wh.forwardedTo.get());
        assertEquals(2L, wh.reqAttrs.get("whOutOfStockCount"));
        assertEquals(4L, wh.reqAttrs.get("whLowStockCount"));
        assertEquals(6L, wh.reqAttrs.get("whAlertTotalCount"));
        assertEquals(5L, wh.reqAttrs.get("whConfirmedOrdersCount"));
        assertEquals(20L, wh.reqAttrs.get("whTotalProductsCount"));
        assertFalse(((List<?>) wh.reqAttrs.get("urgentWarehouseProducts")).isEmpty());

        // TECHNICAL
        ServletHarness tech = new ServletHarness(sessionWith(userWithRole(4, "TECHNICAL")));
        servlet.doGet(tech.request, tech.response);
        assertEquals("/WEB-INF/views/staff/dashboard.jsp", tech.forwardedTo.get());
        assertEquals(2L, tech.reqAttrs.get("techReceivedCount"));
        assertEquals(1L, tech.reqAttrs.get("techProcessingCount"));
        assertEquals(4L, tech.reqAttrs.get("techCompletedMonthCount"));
        assertEquals(9L, tech.reqAttrs.get("techTotalWarrantyCount"));
        assertFalse(((List<?>) tech.reqAttrs.get("urgentTechnicalTickets")).isEmpty());
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> s = new HashMap<>();
        s.put("currentUser", user);
        return s;
    }

    private static class StubConsultationDAO extends ConsultationDAO {
        @Override
        public Map<String, Long> countByStatus() {
            return Map.of("ALL", 5L, "PENDING", 4L, "ANSWERED", 1L, "CLOSED", 0L);
        }
    }

    private static class StubOrderDAO extends OrderDAO {
        @Override
        public Map<String, Long> countByStatus() {
            return Map.of(
                    Order.STATUS_PENDING, 3L,
                    Order.STATUS_PENDING_APPROVAL, 1L,
                    Order.STATUS_CONFIRMED, 5L
            );
        }

        @Override
        public long countPendingBankReconciliation() {
            return 2L;
        }

        @Override
        public long countCompletedThisMonth() {
            return 7L;
        }

        @Override
        public List<Order> findUrgentOrdersForSales(int limit) {
            Order o = new Order();
            o.setOrderId(101);
            o.setCustomerName("Nguyễn Văn An");
            o.setStatus(Order.STATUS_PENDING);
            o.setCreatedDate(LocalDateTime.of(2026, 12, 10, 10, 0));
            return List.of(o);
        }
    }

    private static class StubWarehouseDAO extends WarehouseDAO {
        @Override
        public Map<String, Long> getInventoryStats() {
            return Map.of(
                    "outOfStockCount", 2L,
                    "lowStockCount", 4L,
                    "totalProducts", 20L
            );
        }

        @Override
        public List<Product> findLowOrOutOfStock(int limit) {
            Product p = new Product();
            p.setProductId(5);
            p.setProductName("Laptop Test");
            p.setStockQuantity(0);
            return List.of(p);
        }
    }

    private static class StubWarrantyDAO extends WarrantyDAO {
        @Override
        public long countOpenByType(String requestType) {
            return 1L;
        }

        @Override
        public Map<String, Long> countSummaryByTypes(Collection<String> allowedTypes) {
            return Map.of(
                    WarrantyRequest.STATUS_RECEIVED, 2L,
                    WarrantyRequest.STATUS_PROCESSING, 1L,
                    WarrantyRequest.STATUS_DONE, 0L,
                    "ALL", 9L
            );
        }

        @Override
        public long countCompletedWarrantyThisMonth() {
            return 4L;
        }

        @Override
        public List<WarrantyRequest> findOpenByType(String requestType, int limit) {
            WarrantyRequest w = new WarrantyRequest();
            w.setRequestId(11);
            w.setOrderId(101);
            w.setProductName("Laptop Test");
            w.setCustomerName("Nguyễn Văn An");
            w.setStatus(WarrantyRequest.STATUS_RECEIVED);
            w.setCreatedDate(LocalDateTime.of(2026, 12, 10, 14, 0));
            return List.of(w);
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, Object> sessionAttrs) {
            HttpSession session = sessionAttrs.isEmpty() ? null : (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        if ("getAttribute".equals(method.getName())) return sessionAttrs.get(args[0]);
                        return null;
                    });
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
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
