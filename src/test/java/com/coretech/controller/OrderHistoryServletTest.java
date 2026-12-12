package com.coretech.controller;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho OrderHistoryServlet (đăng nhập, danh sách, chi tiết chính chủ, chống IDOR, hủy đơn PRG & lỗi JPA)
class OrderHistoryServletTest {

    private User customer(int id, String username, String fullname) {
        return new User(id, 5, username, null, fullname, username + "@gmail.com", "0911000001", true, "CUSTOMER");
    }

    @Test
    void doGetVaDoPost_chuaDangNhap_redirectLogin() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        ServletHarness hGet = new ServletHarness(Map.of(), new HashMap<>());
        new OrderHistoryServlet(dao).doGet(hGet.request, hGet.response);
        assertEquals("/QLBHDT/login?error=login_required", hGet.redirectedTo.get());

        ServletHarness hPost = new ServletHarness(Map.of("action", "cancel", "orderId", "5"), new HashMap<>());
        new OrderHistoryServlet(dao).doPost(hPost.request, hPost.response);
        assertEquals("/QLBHDT/login?error=login_required", hPost.redirectedTo.get());
    }

    @Test
    void doGet_xemDanhSachVaChiTietChinhChu_napDayDuDuLieu() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order o1 = new Order(1, 5, 2, null, Order.CHANNEL_ONLINE, Order.STATUS_COMPLETED,
                "12 Nguyễn Huệ, TP.HCM", LocalDateTime.of(2026, 10, 5, 9, 15));
        o1.setTotalAmount(new BigDecimal("22800000"));
        o1.setTotalQuantity(3);
        Order o5 = new Order(5, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING,
                "12 Nguyễn Huệ, TP.HCM", LocalDateTime.of(2026, 11, 27, 14, 0));
        o5.setTotalAmount(new BigDecimal("3500000"));
        o5.setTotalQuantity(1);
        dao.allOrders.add(o5);
        dao.allOrders.add(o1);

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        // Xem danh sách tổng
        ServletHarness hList = new ServletHarness(Map.of(), session);
        new OrderHistoryServlet(dao).doGet(hList.request, hList.response);
        assertEquals("/WEB-INF/views/client/orders.jsp", hList.forwardedTo.get());
        assertEquals(2, ((List<?>) hList.reqAttrs.get("orders")).size());
        assertNull(hList.reqAttrs.get("selectedOrder"));
        assertNull(hList.reqAttrs.get("error"));

        // Xem chi tiết đơn chính chủ #1
        ServletHarness hDetail = new ServletHarness(Map.of("id", "1"), session);
        new OrderHistoryServlet(dao).doGet(hDetail.request, hDetail.response);
        assertEquals("/WEB-INF/views/client/orders.jsp", hDetail.forwardedTo.get());
        assertSame(o1, hDetail.reqAttrs.get("selectedOrder"));
        assertEquals("05/10/2026 09:15", hDetail.reqAttrs.get("selectedOrderDate"));
        assertNull(hDetail.reqAttrs.get("error"));
    }

    @Test
    void doGet_chongIDORVaIdKhongHopLe_baoLoiKhongLoDuLieu() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order o4 = new Order(4, 6, 2, 2, Order.CHANNEL_ONLINE, Order.STATUS_SHIPPING,
                "45 Lê Lợi, TP.HCM", LocalDateTime.of(2026, 11, 25, 10, 0));
        dao.allOrders.add(o4);

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        // khach01 thử xem đơn #4 của khach02 -> chặn IDOR
        ServletHarness hIdor = new ServletHarness(Map.of("id", "4"), session);
        new OrderHistoryServlet(dao).doGet(hIdor.request, hIdor.response);
        assertEquals("/WEB-INF/views/client/orders.jsp", hIdor.forwardedTo.get());
        assertNull(hIdor.reqAttrs.get("selectedOrder"));
        assertEquals("Không tìm thấy đơn hàng hoặc bạn không có quyền xem đơn này.", hIdor.reqAttrs.get("error"));

        // ID không hợp lệ (chữ / số âm)
        ServletHarness hBad = new ServletHarness(Map.of("id", "abc"), session);
        new OrderHistoryServlet(dao).doGet(hBad.request, hBad.response);
        assertNull(hBad.reqAttrs.get("selectedOrder"));
        assertNotNull(hBad.reqAttrs.get("error"));

        ServletHarness hNeg = new ServletHarness(Map.of("id", "-5"), session);
        new OrderHistoryServlet(dao).doGet(hNeg.request, hNeg.response);
        assertNull(hNeg.reqAttrs.get("selectedOrder"));
        assertNotNull(hNeg.reqAttrs.get("error"));
    }

    @Test
    void doPost_huyDonPendingThanhCong_redirectPRGVaBoQuaUserIdGia() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order o5 = new Order(5, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING,
                "12 Nguyễn Huệ", LocalDateTime.now());
        dao.allOrders.add(o5);

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        // Cố tình truyền userId=6 giả mạo -> phải dùng userId=5 từ session
        ServletHarness h = new ServletHarness(Map.of("action", "cancel", "orderId", "5", "userId", "6"), session);
        new OrderHistoryServlet(dao).doPost(h.request, h.response);

        assertEquals(5, dao.lastCancelUserId);
        assertEquals(5, dao.lastCancelOrderId);
        assertEquals("/QLBHDT/orders?id=5&message=cancelled", h.redirectedTo.get());
    }

    @Test
    void doPost_huyDonThatBaiHoacThamSoSai_redirectMaLoiChinhXac() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        // Đơn #1 đã COMPLETED và đơn #4 thuộc khach02
        dao.allOrders.add(new Order(1, 5, 2, null, Order.CHANNEL_ONLINE, Order.STATUS_COMPLETED, "12 NH", LocalDateTime.now()));
        dao.allOrders.add(new Order(4, 6, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING, "45 LL", LocalDateTime.now()));

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        // Hủy đơn đã COMPLETED -> cannot_cancel
        ServletHarness hCompleted = new ServletHarness(Map.of("action", "cancel", "orderId", "1"), session);
        new OrderHistoryServlet(dao).doPost(hCompleted.request, hCompleted.response);
        assertEquals("/QLBHDT/orders?error=cannot_cancel", hCompleted.redirectedTo.get());

        // khach01 thử hủy đơn #4 của khach02 -> cannot_cancel
        ServletHarness hOther = new ServletHarness(Map.of("action", "cancel", "orderId", "4"), session);
        new OrderHistoryServlet(dao).doPost(hOther.request, hOther.response);
        assertEquals("/QLBHDT/orders?error=cannot_cancel", hOther.redirectedTo.get());

        // Action không hợp lệ -> invalid_action
        ServletHarness hBadAction = new ServletHarness(Map.of("action", "delete", "orderId", "1"), session);
        new OrderHistoryServlet(dao).doPost(hBadAction.request, hBadAction.response);
        assertEquals("/QLBHDT/orders?error=invalid_action", hBadAction.redirectedTo.get());

        // orderId sai định dạng -> invalid_order
        ServletHarness hBadOrder = new ServletHarness(Map.of("action", "cancel", "orderId", "xyz"), session);
        new OrderHistoryServlet(dao).doPost(hBadOrder.request, hBadOrder.response);
        assertEquals("/QLBHDT/orders?error=invalid_order", hBadOrder.redirectedTo.get());
    }

    @Test
    void doGetVaDoPost_loiJPA_khongVang500() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        dao.throwOnCall = new PersistenceException("Simulated DB failure");

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        ServletHarness hGet = new ServletHarness(Map.of(), session);
        assertDoesNotThrow(() -> new OrderHistoryServlet(dao).doGet(hGet.request, hGet.response));
        assertEquals("/WEB-INF/views/client/orders.jsp", hGet.forwardedTo.get());
        assertTrue(hGet.reqAttrs.get("error").toString().contains("Hệ thống đang bận"));

        ServletHarness hPost = new ServletHarness(Map.of("action", "cancel", "orderId", "5"), session);
        assertDoesNotThrow(() -> new OrderHistoryServlet(dao).doPost(hPost.request, hPost.response));
        assertEquals("/QLBHDT/orders?error=system_error", hPost.redirectedTo.get());
    }

    @Test
    void doPost_huyDonDaPaid_biChanVaFlashThongBaoHoanTien() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order paidOrder = new Order(77, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING,
                "12 Nguyễn Huệ", LocalDateTime.now());
        paidOrder.setPaymentMethod(Order.PAYMENT_METHOD_BANK_TRANSFER);
        paidOrder.setPaymentStatus(Order.PAYMENT_STATUS_PAID);
        dao.allOrders.add(paidOrder);
        dao.throwOnCancel = new OrderDAO.OrderBusinessException(
                "Đơn hàng #77 đã được thanh toán nên không thể tự hủy. Vui lòng liên hệ nhân viên bán hàng để được hỗ trợ hoàn tiền.");

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        ServletHarness hPost = new ServletHarness(Map.of("action", "cancel", "orderId", "77"), session);
        new OrderHistoryServlet(dao).doPost(hPost.request, hPost.response);
        assertEquals("/QLBHDT/orders?id=77&error=paid_cannot_cancel", hPost.redirectedTo.get());
        assertTrue(String.valueOf(session.get(OrderHistoryServlet.SESSION_FLASH_ERROR_KEY)).contains("hoàn tiền"));

        // doGet tiếp theo đọc flash error từ session và xóa sau khi hiển thị
        dao.throwOnCancel = null;
        ServletHarness hGet = new ServletHarness(Map.of("id", "77", "error", "paid_cannot_cancel"), session);
        new OrderHistoryServlet(dao).doGet(hGet.request, hGet.response);
        assertTrue(String.valueOf(hGet.reqAttrs.get("error")).contains("hoàn tiền"));
        assertNull(session.get(OrderHistoryServlet.SESSION_FLASH_ERROR_KEY));
    }

    @Test
    void doGet_donCuThieuNgayHoacKhongCoSanPham_anToanKhongNull() throws Exception {
        StubOrderDAO dao = new StubOrderDAO();
        Order legacyOrder = new Order(5, 5, null, null, null, Order.STATUS_PENDING, null, null);
        legacyOrder.setItems(null);
        dao.allOrders.add(legacyOrder);

        Map<String, Object> session = new HashMap<>();
        session.put("currentUser", customer(5, "khach01", "Nguyễn Văn An"));

        ServletHarness hDetail = new ServletHarness(Map.of("id", "5"), session);
        assertDoesNotThrow(() -> new OrderHistoryServlet(dao).doGet(hDetail.request, hDetail.response));
        assertEquals("/WEB-INF/views/client/orders.jsp", hDetail.forwardedTo.get());
        Order selected = (Order) hDetail.reqAttrs.get("selectedOrder");
        assertNotNull(selected);
        assertNotNull(selected.getItems());
        assertTrue(selected.getItems().isEmpty());
        assertEquals("", hDetail.reqAttrs.get("selectedOrderDate"));
    }

    private static class StubOrderDAO extends OrderDAO {
        final List<Order> allOrders = new ArrayList<>();
        RuntimeException throwOnCall;
        RuntimeException throwOnCancel;
        int lastCancelOrderId;
        int lastCancelUserId;

        @Override
        public List<Order> findByUserId(int userId) {
            if (throwOnCall != null) {
                throw throwOnCall;
            }
            List<Order> result = new ArrayList<>();
            for (Order o : allOrders) {
                if (o.getCustomerId() == userId) {
                    result.add(o);
                }
            }
            return result;
        }

        @Override
        public Order findByIdAndUserId(int orderId, int userId) {
            if (throwOnCall != null) {
                throw throwOnCall;
            }
            for (Order o : allOrders) {
                if (o.getOrderId() == orderId && o.getCustomerId() == userId) {
                    return o;
                }
            }
            return null;
        }

        @Override
        public boolean cancelOrderByCustomer(int orderId, int userId) {
            lastCancelOrderId = orderId;
            lastCancelUserId = userId;
            if (throwOnCancel != null) {
                throw throwOnCancel;
            }
            if (throwOnCall != null) {
                throw throwOnCall;
            }
            for (Order o : allOrders) {
                if (o.getOrderId() == orderId && o.getCustomerId() == userId && o.isCancellableByCustomer()) {
                    o.setStatus(Order.STATUS_CANCELLED);
                    return true;
                }
            }
            return false;
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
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
                        }
                        return null;
                    });
        }
    }
}
