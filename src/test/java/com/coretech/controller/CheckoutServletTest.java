package com.coretech.controller;

import com.coretech.dao.OrderDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.dao.PromotionDAO;
import com.coretech.entity.Order;
import com.coretech.entity.Product;
import com.coretech.entity.Promotion;
import com.coretech.entity.User;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho CheckoutServlet (chặn chưa đăng nhập/giỏ rỗng, validate địa chỉ, đặt hàng PRG không tin giá client, chống IDOR & bắt lỗi)
class CheckoutServletTest {

    private User sampleCustomer(int id, String username, String fullname) {
        return new User(id, 5, username, null, fullname, username + "@gmail.com", "0911000001", true, "CUSTOMER");
    }

    @Test
    void doGet_chuaDangNhapHoacGioTrong_redirectDung() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubOrderDAO oDao = new StubOrderDAO();

        // Chưa đăng nhập
        ServletHarness hGuest = new ServletHarness(Map.of(), new HashMap<>());
        new CheckoutServlet(pDao, oDao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // Đã đăng nhập nhưng giỏ rỗng
        Map<String, Object> sessionEmpty = new HashMap<>();
        sessionEmpty.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        ServletHarness hEmpty = new ServletHarness(Map.of(), sessionEmpty);
        new CheckoutServlet(pDao, oDao).doGet(hEmpty.request, hEmpty.response);
        assertEquals("/QLBHDT/cart?error=empty", hEmpty.redirectedTo.get());
    }

    @Test
    void doGet_gioHopLe_napGiaTuoiTuDBVaCoTrangThaiCanDuyet() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(1, new Product(1, 1, "iPhone 15 128GB", "Chip A16", new BigDecimal("22000000"), 10, true));
        StubOrderDAO oDao = new StubOrderDAO();

        Map<String, Object> sessionAttrs = new HashMap<>();
        sessionAttrs.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(1, 3)));

        ServletHarness h = new ServletHarness(Map.of(), sessionAttrs);
        new CheckoutServlet(pDao, oDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/checkout.jsp", h.forwardedTo.get());
        assertEquals(3, h.reqAttrs.get("cartTotalItems"));
        assertEquals(0, new BigDecimal("66000000").compareTo((BigDecimal) h.reqAttrs.get("cartSubtotal")));
        assertEquals(true, h.reqAttrs.get("requiresApproval"));
    }

    @Test
    void doPost_validateDiaChiLoi_giuFormVaGioHangKhongTaoDon() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 50, true));
        StubOrderDAO oDao = new StubOrderDAO();

        Map<String, Object> sessionAttrs = new HashMap<>();
        sessionAttrs.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 2)));
        sessionAttrs.put(CartServlet.SESSION_CART_TOTAL_KEY, 2);

        // Địa chỉ quá ngắn
        ServletHarness hShort = new ServletHarness(Map.of("shippingAddress", "123"), sessionAttrs);
        new CheckoutServlet(pDao, oDao).doPost(hShort.request, hShort.response);

        assertEquals("/WEB-INF/views/client/checkout.jsp", hShort.forwardedTo.get());
        assertNotNull(hShort.reqAttrs.get("error"));
        assertEquals("123", hShort.reqAttrs.get("shippingAddress"));
        assertFalse(oDao.placeOrderCalled, "Không được gọi placeOrder khi địa chỉ không hợp lệ");
        assertEquals(2, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY), "Giỏ hàng phải được giữ nguyên");
    }

    @Test
    void doPost_datHangThanhCong_khongTinGiaClientXoaGioVaPRG() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 50, true));
        StubOrderDAO oDao = new StubOrderDAO();
        oDao.nextOrderId = 101;

        Map<String, Object> sessionAttrs = new HashMap<>();
        sessionAttrs.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 2)));
        sessionAttrs.put(CartServlet.SESSION_CART_TOTAL_KEY, 2);

        // Cố tình chèn tham số giả (price=1, total=1, userId=999, status=COMPLETED)
        Map<String, String> params = new HashMap<>();
        params.put("shippingAddress", "  12 Nguyễn Huệ, Quận 1, TP.HCM  ");
        params.put("price", "1");
        params.put("total", "1");
        params.put("userId", "999");
        params.put("status", "COMPLETED");

        ServletHarness h = new ServletHarness(params, sessionAttrs);
        new CheckoutServlet(pDao, oDao).doPost(h.request, h.response);

        assertTrue(oDao.placeOrderCalled);
        assertEquals(5, oDao.capturedUserId, "Phải lấy userId từ session, bỏ qua userId giả từ request");
        assertEquals("12 Nguyễn Huệ, Quận 1, TP.HCM", oDao.capturedAddress);
        assertEquals(Map.of(9, 2), oDao.capturedCart);
        assertEquals("/QLBHDT/checkout?success=1&orderId=101", h.redirectedTo.get());
        assertNull(sessionAttrs.get(CartServlet.SESSION_CART_KEY), "Đặt hàng xong phải xóa sạch giỏ hàng");
        assertEquals(0, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));
    }

    @Test
    void doGet_xacNhanThanhCongVaChongIDOR() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubOrderDAO oDao = new StubOrderDAO();
        Order order101 = new Order(101, 5, null, null, Order.CHANNEL_ONLINE, Order.STATUS_PENDING,
                "12 Nguyễn Huệ, Quận 1, TP.HCM", LocalDateTime.of(2026, 12, 4, 15, 30));
        order101.setTotalAmount(new BigDecimal("800000"));
        oDao.ordersById.put(101, order101);

        // Chính chủ khach01 (userId = 5) xem xác nhận -> hiển thị đầy đủ
        Map<String, Object> ownerSession = new HashMap<>();
        ownerSession.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        ServletHarness hOwner = new ServletHarness(Map.of("success", "1", "orderId", "101"), ownerSession);
        new CheckoutServlet(pDao, oDao).doGet(hOwner.request, hOwner.response);
        assertEquals("/WEB-INF/views/client/checkout.jsp", hOwner.forwardedTo.get());
        assertSame(order101, hOwner.reqAttrs.get("orderConfirmed"));
        assertEquals("04/12/2026 15:30", hOwner.reqAttrs.get("orderCreatedDateFormatted"));

        // Người khác khach02 (userId = 6) thử mở /checkout?success=1&orderId=101 -> bị chặn (chống IDOR)
        Map<String, Object> otherSession = new HashMap<>();
        otherSession.put("currentUser", sampleCustomer(6, "khach02", "Trần Thị Bình"));
        ServletHarness hOther = new ServletHarness(Map.of("success", "1", "orderId", "101"), otherSession);
        new CheckoutServlet(pDao, oDao).doGet(hOther.request, hOther.response);
        assertEquals("/QLBHDT/cart?error=order_not_found", hOther.redirectedTo.get());
        assertNull(hOther.reqAttrs.get("orderConfirmed"));
    }

    @Test
    void doPost_batOrderBusinessExceptionVaPersistenceException_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 1, true));

        // 1. OrderBusinessException (hết hàng / vượt tồn kho ngay lúc chốt đơn)
        StubOrderDAO oDaoBiz = new StubOrderDAO();
        oDaoBiz.throwOnPlace = new OrderDAO.OrderBusinessException("Sản phẩm \"Chuột Logitech G102\" không đủ tồn kho.");
        Map<String, Object> s1 = new HashMap<>();
        s1.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        s1.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 5)));

        ServletHarness hBiz = new ServletHarness(Map.of("shippingAddress", "12 Nguyễn Huệ, TP.HCM"), s1);
        new CheckoutServlet(pDao, oDaoBiz).doPost(hBiz.request, hBiz.response);
        assertEquals("/WEB-INF/views/client/checkout.jsp", hBiz.forwardedTo.get());
        assertEquals("Sản phẩm \"Chuột Logitech G102\" không đủ tồn kho.", hBiz.reqAttrs.get("error"));
        assertEquals("12 Nguyễn Huệ, TP.HCM", hBiz.reqAttrs.get("shippingAddress"));

        // 2. PersistenceException -> không văng HTTP 500
        StubOrderDAO oDaoDb = new StubOrderDAO();
        oDaoDb.throwOnPlace = new PersistenceException("Simulated DB timeout");
        Map<String, Object> s2 = new HashMap<>();
        s2.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        s2.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 1)));

        ServletHarness hDb = new ServletHarness(Map.of("shippingAddress", "12 Nguyễn Huệ, TP.HCM"), s2);
        assertDoesNotThrow(() -> new CheckoutServlet(pDao, oDaoDb).doPost(hDb.request, hDb.response));
        assertEquals("/WEB-INF/views/client/checkout.jsp", hDb.forwardedTo.get());
        assertTrue(hDb.reqAttrs.get("error").toString().contains("Hệ thống đang bận"));
    }

    @Test
    void doPost_apMaVoucherHopLeVaHetHanVaDatHangTruyenPromoCode() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 50, true));
        StubOrderDAO oDao = new StubOrderDAO();
        oDao.nextOrderId = 202;

        LocalDate today = LocalDate.now();
        StubPromotionDAO promoDao = new StubPromotionDAO();
        promoDao.byCode.put("WELCOME10", new Promotion(1, "WELCOME10", Promotion.TYPE_PERCENT,
                new BigDecimal("10"), today.minusDays(1), today.plusDays(10)));
        promoDao.byCode.put("TET2026", new Promotion(3, "TET2026", Promotion.TYPE_PERCENT,
                new BigDecimal("15"), today.minusDays(30), today.minusDays(5)));

        Map<String, Object> sessionAttrs = new HashMap<>();
        sessionAttrs.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 2))); // subtotal = 800,000

        // 1. Áp mã hợp lệ -> trừ 10% = 80,000 -> còn 720,000 và giữ nguyên địa chỉ
        ServletHarness hApply = new ServletHarness(Map.of(
                "action", "apply_promo",
                "promoCode", "welcome10",
                "shippingAddress", "12 Nguyễn Huệ"
        ), sessionAttrs);
        new CheckoutServlet(pDao, oDao, promoDao).doPost(hApply.request, hApply.response);
        assertEquals("/WEB-INF/views/client/checkout.jsp", hApply.forwardedTo.get());
        assertEquals("12 Nguyễn Huệ", hApply.reqAttrs.get("shippingAddress"));
        assertEquals(0, new BigDecimal("80000").compareTo((BigDecimal) hApply.reqAttrs.get("discountAmount")));
        assertEquals(0, new BigDecimal("720000").compareTo((BigDecimal) hApply.reqAttrs.get("cartFinalTotal")));
        assertEquals("WELCOME10", sessionAttrs.get(CheckoutServlet.SESSION_PROMO_CODE_KEY));

        // 2. Áp mã hết hạn -> báo lỗi rõ ràng và không giảm tiền
        ServletHarness hExp = new ServletHarness(Map.of(
                "action", "apply_promo",
                "promoCode", "TET2026",
                "shippingAddress", "12 Nguyễn Huệ"
        ), sessionAttrs);
        new CheckoutServlet(pDao, oDao, promoDao).doPost(hExp.request, hExp.response);
        assertTrue(hExp.reqAttrs.get("promoError").toString().contains("hết hạn"));
        assertEquals(0, BigDecimal.ZERO.compareTo((BigDecimal) hExp.reqAttrs.get("discountAmount")));

        // 3. Đặt hàng kèm promoCode hợp lệ -> gọi overload 4 tham số và xóa promo khỏi session
        ServletHarness hPlace = new ServletHarness(Map.of(
                "action", "place_order",
                "promoCode", "WELCOME10",
                "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM"
        ), sessionAttrs);
        new CheckoutServlet(pDao, oDao, promoDao).doPost(hPlace.request, hPlace.response);
        assertEquals("WELCOME10", oDao.capturedPromoCode);
        assertEquals("/QLBHDT/checkout?success=1&orderId=202", hPlace.redirectedTo.get());
        assertNull(sessionAttrs.get(CheckoutServlet.SESSION_PROMO_CODE_KEY));
    }

    @Test
    void doPost_paymentMethodWhitelist_boQuaPaymentStatusGiaVaRedirectBankTransferVeOrders() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 50, true));
        StubOrderDAO oDao = new StubOrderDAO();
        oDao.nextOrderId = 303;

        LocalDate today = LocalDate.now();
        StubPromotionDAO promoDao = new StubPromotionDAO();
        promoDao.byCode.put("WELCOME10", new Promotion(1, "WELCOME10", Promotion.TYPE_PERCENT,
                new BigDecimal("10"), today.minusDays(1), today.plusDays(10)));

        // 1. Từ chối paymentMethod ngoài whitelist (CRYPTO / FREE) -> PRG redirect + flash error, không tạo đơn
        for (String badMethod : List.of("CRYPTO", "FREE")) {
            Map<String, Object> sessBad = new HashMap<>();
            sessBad.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
            sessBad.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 1)));
            ServletHarness hBad = new ServletHarness(Map.of(
                    "action", "place_order",
                    "shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM",
                    "paymentMethod", badMethod
            ), sessBad);
            new CheckoutServlet(pDao, oDao, promoDao).doPost(hBad.request, hBad.response);
            assertEquals("/QLBHDT/checkout?error=invalid_payment_method", hBad.redirectedTo.get());
            assertEquals(CheckoutServlet.INVALID_PAYMENT_METHOD_MESSAGE,
                    sessBad.get(CheckoutServlet.SESSION_FLASH_ERROR_KEY));
            assertFalse(oDao.placeOrderCalled, "Không được gọi placeOrder với paymentMethod=" + badMethod);
        }

        // 2. Áp mã voucher phải giữ nguyên paymentMethod=BANK_TRANSFER và shippingAddress
        Map<String, Object> sessBank = new HashMap<>();
        sessBank.put("currentUser", sampleCustomer(5, "khach01", "Nguyễn Văn An"));
        sessBank.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 2)));
        ServletHarness hApply = new ServletHarness(Map.of(
                "action", "apply_promo",
                "promoCode", "WELCOME10",
                "shippingAddress", "12 Nguyễn Huệ, Q1",
                "paymentMethod", "BANK_TRANSFER"
        ), sessBank);
        new CheckoutServlet(pDao, oDao, promoDao).doPost(hApply.request, hApply.response);
        assertEquals("BANK_TRANSFER", hApply.reqAttrs.get("paymentMethod"));
        assertEquals("12 Nguyễn Huệ, Q1", hApply.reqAttrs.get("shippingAddress"));

        // 3. Đặt đơn BANK_TRANSFER kèm tham số giả paymentStatus=PAID -> vẫn gọi placeOrder với BANK_TRANSFER và redirect về /orders?id=303
        Map<String, String> bankParams = new HashMap<>();
        bankParams.put("action", "place_order");
        bankParams.put("shippingAddress", "12 Nguyễn Huệ, Quận 1, TP.HCM");
        bankParams.put("paymentMethod", "bank_transfer");
        bankParams.put("paymentStatus", "PAID");
        ServletHarness hBank = new ServletHarness(bankParams, sessBank);
        new CheckoutServlet(pDao, oDao, promoDao).doPost(hBank.request, hBank.response);

        assertTrue(oDao.placeOrderCalled);
        assertEquals(Order.PAYMENT_METHOD_BANK_TRANSFER, oDao.capturedPaymentMethod);
        assertEquals("WELCOME10", oDao.capturedPromoCode);
        assertEquals("/QLBHDT/orders?id=303&message=placed_bank_transfer", hBank.redirectedTo.get());
        assertNull(sessBank.get(CartServlet.SESSION_CART_KEY));
        assertNull(sessBank.get(CheckoutServlet.SESSION_PAYMENT_METHOD_KEY));
    }

    private static class StubPromotionDAO extends PromotionDAO {
        final Map<String, Promotion> byCode = new HashMap<>();

        @Override
        public Promotion findByCode(String code) {
            return byCode.get(code != null ? code.trim().toUpperCase() : "");
        }

        @Override
        public List<Promotion> findActivePromotions() {
            return Collections.emptyList();
        }
    }

    private static class StubProductDAO extends ProductDAO {
        final Map<Integer, Product> byId = new HashMap<>();

        @Override
        public Product findPublicById(int productId) {
            return byId.get(productId);
        }
    }

    private static class StubOrderDAO extends OrderDAO {
        final Map<Integer, Order> ordersById = new HashMap<>();
        boolean placeOrderCalled;
        int capturedUserId;
        String capturedAddress;
        Map<Integer, Integer> capturedCart;
        String capturedPromoCode;
        String capturedPaymentMethod;
        int nextOrderId = 100;
        RuntimeException throwOnPlace;

        @Override
        public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities) {
            return placeOrder(userId, shippingAddress, productQuantities, null, Order.PAYMENT_METHOD_COD);
        }

        @Override
        public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities, String promoCode) {
            return placeOrder(userId, shippingAddress, productQuantities, promoCode, Order.PAYMENT_METHOD_COD);
        }

        @Override
        public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities,
                              String promoCode, String paymentMethod) {
            placeOrderCalled = true;
            capturedUserId = userId;
            capturedAddress = shippingAddress;
            capturedCart = new LinkedHashMap<>(productQuantities);
            capturedPromoCode = promoCode;
            capturedPaymentMethod = paymentMethod;
            if (throwOnPlace != null) {
                throw throwOnPlace;
            }
            return nextOrderId;
        }

        @Override
        public Order findByIdAndUserId(int orderId, int userId) {
            Order o = ordersById.get(orderId);
            if (o != null && o.getCustomerId() == userId) {
                return o;
            }
            return null;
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
