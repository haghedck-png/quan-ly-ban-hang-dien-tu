package com.coretech.controller.staff;

import com.coretech.dao.OrderDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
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

// Kiểm thử đơn vị cho SalesOrderServlet (RBAC 403, duyệt đơn lớn chỉ ADMIN, đẩy trạng thái, hủy đơn & bắt lỗi JPA)
class SalesOrderServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 1, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_chuaDangNhapRedirectLogin_vaCustomerWarehouseTechnicalBi403() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();

        // Chưa đăng nhập -> 302 login
        ServletHarness hGuest = new ServletHarness(Map.of(), new HashMap<>());
        new SalesOrderServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // CUSTOMER, WAREHOUSE, TECHNICAL bị 403 cả GET lẫn POST
        for (String role : new String[]{"CUSTOMER", "WAREHOUSE", "TECHNICAL"}) {
            ServletHarness hGet = new ServletHarness(Map.of(), sessionWith(userWithRole(3, role)));
            new SalesOrderServlet(dao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get(), role + " phải bị 403 ở doGet");
            assertEquals("/WEB-INF/views/common/403.jsp", hGet.forwardedTo.get());

            ServletHarness hPost = new ServletHarness(
                    Map.of("action", "approve", "orderId", "6"), sessionWith(userWithRole(3, role)));
            new SalesOrderServlet(dao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get(), role + " phải bị 403 ở doPost");
            assertFalse(dao.updateCalled);
        }
    }

    @Test
    void doGet_locCatKeyword100KyTuVaTotalItems0VaXemChiTietDon() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order o6 = new Order(6, 6, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING_APPROVAL,
                "45 Lê Lợi", LocalDateTime.of(2026, 11, 27, 10, 0));
        o6.setTotalAmount(new BigDecimal("69800000"));
        dao.byId.put(6, o6);
        dao.totalCount = 0;

        String longKw = "x".repeat(140);
        ServletHarness h = new ServletHarness(
                Map.of("keyword", longKw, "status", "PENDING_APPROVAL", "id", "6"),
                sessionWith(userWithRole(2, "SALES")));
        new SalesOrderServlet(dao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/staff/orders.jsp", h.forwardedTo.get());
        assertEquals(100, dao.lastCountKeyword.length(), "Keyword phải bị cắt còn 100 ký tự");
        assertFalse(dao.findAllCalled, "totalItems == 0 phải bỏ qua findAllFiltered");
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertEquals(false, h.reqAttrs.get("isAdmin"));
        assertSame(o6, h.reqAttrs.get("selectedOrder"));
    }

    @Test
    void doPost_approveDonLon_salesBiChanVaAdminDuyetThanhCong() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();

        // SALES cố gửi POST action=approve -> bị chặn cứng tại Servlet, không gọi DAO
        Map<String, Object> salesSession = sessionWith(userWithRole(2, "SALES"));
        ServletHarness hSales = new ServletHarness(
                Map.of("action", "approve", "orderId", "6"), salesSession);
        new SalesOrderServlet(dao).doPost(hSales.request, hSales.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=6&error=forbidden_approval", hSales.redirectedTo.get());
        assertFalse(dao.updateCalled, "SALES không được gọi DAO để approve đơn lớn");
        assertNotNull(salesSession.get(SalesOrderServlet.SESSION_FLASH_ERROR_KEY));

        // ADMIN gửi POST action=approve -> chuyển CONFIRMED với isAdmin = true
        ServletHarness hAdmin = new ServletHarness(
                Map.of("action", "approve", "orderId", "6"), sessionWith(userWithRole(1, "ADMIN")));
        new SalesOrderServlet(dao).doPost(hAdmin.request, hAdmin.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=6&message=approved", hAdmin.redirectedTo.get());
        assertTrue(dao.updateCalled);
        assertEquals(Order.STATUS_CONFIRMED, dao.lastNextStatus);
        assertEquals(1, dao.lastStaffId);
        assertTrue(dao.lastIsAdmin);
    }

    @Test
    void doPost_advanceVaCancelVaLoiBusinessVaLoiJPA_khongVang500() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();

        // Advance hợp lệ: CONFIRMED -> SHIPPING
        ServletHarness hShip = new ServletHarness(
                Map.of("action", "advance", "orderId", "5", "nextStatus", "SHIPPING"),
                sessionWith(userWithRole(2, "SALES")));
        new SalesOrderServlet(dao).doPost(hShip.request, hShip.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=5&message=updated", hShip.redirectedTo.get());
        assertEquals(Order.STATUS_SHIPPING, dao.lastNextStatus);
        assertFalse(dao.lastIsAdmin);

        // Advance trạng thái ngoài whitelist (ví dụ PENDING quay ngược) -> invalid_status
        dao.updateCalled = false;
        ServletHarness hBack = new ServletHarness(
                Map.of("action", "advance", "orderId", "5", "nextStatus", "PENDING"),
                sessionWith(userWithRole(2, "SALES")));
        new SalesOrderServlet(dao).doPost(hBack.request, hBack.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=5&error=invalid_status", hBack.redirectedTo.get());
        assertFalse(dao.updateCalled);

        // Cancel hợp lệ -> message=cancelled
        ServletHarness hCancel = new ServletHarness(
                Map.of("action", "cancel", "orderId", "5"),
                sessionWith(userWithRole(2, "SALES")));
        new SalesOrderServlet(dao).doPost(hCancel.request, hCancel.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=5&message=cancelled", hCancel.redirectedTo.get());
        assertEquals(Order.STATUS_CANCELLED, dao.lastNextStatus);

        // OrderBusinessException -> flash error + error=business
        dao.throwOnUpdate = new OrderDAO.OrderBusinessException("Chỉ Quản trị viên (ADMIN) mới có quyền hủy đơn lớn.");
        Map<String, Object> sBiz = sessionWith(userWithRole(2, "SALES"));
        ServletHarness hBiz = new ServletHarness(Map.of("action", "cancel", "orderId", "6"), sBiz);
        new SalesOrderServlet(dao).doPost(hBiz.request, hBiz.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=6&error=business", hBiz.redirectedTo.get());
        assertEquals("Chỉ Quản trị viên (ADMIN) mới có quyền hủy đơn lớn.",
                sBiz.get(SalesOrderServlet.SESSION_FLASH_ERROR_KEY));

        // PersistenceException -> không văng 500
        dao.throwOnUpdate = new PersistenceException("Simulated DB down");
        ServletHarness hDbPost = new ServletHarness(
                Map.of("action", "cancel", "orderId", "5"), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new SalesOrderServlet(dao).doPost(hDbPost.request, hDbPost.response));
        assertEquals("/QLBHDT/staff/sales/orders?id=5&error=system_error", hDbPost.redirectedTo.get());

        dao.throwOnRead = new PersistenceException("Simulated DB down");
        ServletHarness hDbGet = new ServletHarness(Map.of(), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new SalesOrderServlet(dao).doGet(hDbGet.request, hDbGet.response));
        assertEquals("/WEB-INF/views/staff/orders.jsp", hDbGet.forwardedTo.get());
        assertNotNull(hDbGet.reqAttrs.get("error"));
    }

    @Test
    void doPost_confirmPayment_rbac403ThanhCongVaLoiNghiepVu() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();

        // CUSTOMER cố gọi confirm_payment -> 403 Forbidden, không gọi DAO
        ServletHarness hCust = new ServletHarness(
                Map.of("action", "confirm_payment", "orderId", "5"),
                sessionWith(userWithRole(5, "CUSTOMER")));
        new SalesOrderServlet(dao).doPost(hCust.request, hCust.response);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, hCust.status.get());
        assertFalse(dao.confirmPaymentCalled);

        // SALES xác nhận thanh toán hợp lệ -> lấy staffId từ session (2), bỏ qua staffId giả (999)
        ServletHarness hSales = new ServletHarness(
                Map.of("action", "confirm_payment", "orderId", "5", "staffId", "999"),
                sessionWith(userWithRole(2, "SALES")));
        new SalesOrderServlet(dao).doPost(hSales.request, hSales.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=5&message=payment_confirmed", hSales.redirectedTo.get());
        assertTrue(dao.confirmPaymentCalled);
        assertEquals(5, dao.lastConfirmOrderId);
        assertEquals(2, dao.lastConfirmStaffId);

        // OrderBusinessException khi đơn đã PAID hoặc CANCELLED -> flash error + PRG error=business
        dao.throwOnConfirm = new OrderDAO.OrderBusinessException("Đơn hàng #5 đã được xác nhận thanh toán trước đó.");
        Map<String, Object> adminSession = sessionWith(userWithRole(1, "ADMIN"));
        ServletHarness hBiz = new ServletHarness(
                Map.of("action", "confirm_payment", "orderId", "5"), adminSession);
        new SalesOrderServlet(dao).doPost(hBiz.request, hBiz.response);
        assertEquals("/QLBHDT/staff/sales/orders?id=5&error=business", hBiz.redirectedTo.get());
        assertEquals("Đơn hàng #5 đã được xác nhận thanh toán trước đó.",
                adminSession.get(SalesOrderServlet.SESSION_FLASH_ERROR_KEY));

        // PersistenceException -> không văng HTTP 500
        dao.throwOnConfirm = new PersistenceException("DB failure");
        ServletHarness hErr = new ServletHarness(
                Map.of("action", "confirm_payment", "orderId", "5"), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new SalesOrderServlet(dao).doPost(hErr.request, hErr.response));
        assertEquals("/QLBHDT/staff/sales/orders?id=5&error=system_error", hErr.redirectedTo.get());
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("currentUser", user);
        return attrs;
    }

    private static class StubOrderDAO extends OrderDAO {
        final Map<Integer, Order> byId = new HashMap<>();
        long totalCount = 1;
        String lastCountKeyword;
        boolean findAllCalled;
        boolean updateCalled;
        String lastNextStatus;
        int lastStaffId;
        boolean lastIsAdmin;
        boolean confirmPaymentCalled;
        int lastConfirmOrderId;
        int lastConfirmStaffId;
        RuntimeException throwOnRead;
        RuntimeException throwOnUpdate;
        RuntimeException throwOnConfirm;

        @Override
        public Map<String, Long> countByStatus() {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return Map.of("ALL", totalCount, Order.STATUS_PENDING_APPROVAL, 1L, Order.STATUS_PENDING, 1L);
        }

        @Override
        public long countAllFiltered(String keyword, String status) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            lastCountKeyword = keyword;
            return totalCount;
        }

        @Override
        public List<Order> findAllFiltered(String keyword, String status, int page, int pageSize) {
            findAllCalled = true;
            return List.copyOf(byId.values());
        }

        @Override
        public Order findByIdForStaff(int orderId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(orderId);
        }

        @Override
        public boolean updateOrderStatus(int orderId, String nextStatus, int staffId, boolean isAdmin) {
            updateCalled = true;
            lastNextStatus = nextStatus;
            lastStaffId = staffId;
            lastIsAdmin = isAdmin;
            if (throwOnUpdate != null) {
                throw throwOnUpdate;
            }
            return true;
        }

        @Override
        public boolean confirmPayment(int orderId, int staffId) {
            confirmPaymentCalled = true;
            lastConfirmOrderId = orderId;
            lastConfirmStaffId = staffId;
            if (throwOnConfirm != null) {
                throw throwOnConfirm;
            }
            return true;
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
        final HttpSession session;
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, String> params, Map<String, Object> sessionAttrs) {
            this.session = (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getAttribute":
                                return sessionAttrs.get(args[0]);
                            case "setAttribute":
                                sessionAttrs.put((String) args[0], args[1]);
                                return null;
                            case "removeAttribute":
                                sessionAttrs.remove(args[0]);
                                return null;
                            default:
                                return null;
                        }
                    });

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getContextPath":
                                return "/QLBHDT";
                            case "getParameter":
                                return params.get(args[0]);
                            case "setAttribute":
                                reqAttrs.put((String) args[0], args[1]);
                                return null;
                            case "getAttribute":
                                return reqAttrs.get(args[0]);
                            case "getSession":
                                return session;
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
                        if ("sendRedirect".equals(method.getName())) {
                            redirectedTo.set((String) args[0]);
                        } else if ("setStatus".equals(method.getName())) {
                            status.set((Integer) args[0]);
                        }
                        return null;
                    });
        }
    }
}
