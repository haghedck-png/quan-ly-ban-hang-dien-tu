package com.coretech.controller;

import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CustomerWarrantyServletTest {

    private User customer(int id) {
        return new User(id, 5, "khach01", null, "Nguyễn Văn An", "an@gmail.com", "0911000001", true, "CUSTOMER");
    }

    @Test
    void guest302_vaCustomerGuiYeuCauHopLeHoacSaiWhitelist() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();

        // Guest -> 302
        Harness hGuest = new Harness(Map.of(), null);
        new CustomerWarrantyServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // Customer GET với orderId + productId hợp lệ -> forward JSP cùng eligibleItem
        Map<String, Object> sess = new HashMap<>();
        sess.put("currentUser", customer(5));
        OrderDetail od = new OrderDetail(4, 2, 8, 1, new BigDecimal("1200000"));
        od.setProductName("SSD Samsung 980 500GB");
        dao.eligible = od;

        Harness hGet = new Harness(Map.of("orderId", "2", "productId", "8"), sess);
        new CustomerWarrantyServlet(dao).doGet(hGet.request, hGet.response);
        assertEquals("/WEB-INF/views/client/warranty-requests.jsp", hGet.forwardedTo.get());
        assertSame(od, hGet.reqAttrs.get("eligibleItem"));

        // Customer POST loại ngoài whitelist -> chặn
        Harness hBadType = new Harness(Map.of(
                "orderId", "2", "productId", "8", "requestType", "FREE_REFUND", "reason", "Lỗi"), sess);
        new CustomerWarrantyServlet(dao).doPost(hBadType.request, hBadType.response);
        assertEquals("/QLBHDT/warranty-requests?orderId=2&productId=8", hBadType.redirectedTo.get());
        assertFalse(dao.createCalled);
        assertNotNull(sess.get(CustomerWarrantyServlet.SESSION_FLASH_ERROR_KEY));

        // Customer POST hợp lệ -> tạo phiếu với customerId từ session
        sess.remove(CustomerWarrantyServlet.SESSION_FLASH_ERROR_KEY);
        Harness hOk = new Harness(Map.of(
                "orderId", "2", "productId", "8", "requestType", "RETURN_BASIC",
                "reason", "Sản phẩm lỗi cổng kết nối", "customerId", "999"), sess);
        new CustomerWarrantyServlet(dao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/warranty-requests", hOk.redirectedTo.get());
        assertTrue(dao.createCalled);
        assertEquals(5, dao.lastCustomerId);
        assertEquals(WarrantyRequest.TYPE_RETURN_BASIC, dao.lastType);
        assertNotNull(sess.get(CustomerWarrantyServlet.SESSION_FLASH_SUCCESS_KEY));
    }

    private static class StubWarrantyDAO extends WarrantyDAO {
        OrderDetail eligible;
        boolean createCalled;
        int lastCustomerId;
        String lastType;

        @Override
        public List<WarrantyRequest> findByCustomerId(int customerId) {
            return List.of();
        }

        @Override
        public OrderDetail findEligibleCompletedOrderDetail(int customerId, int orderId, int productId) {
            return eligible;
        }

        @Override
        public int createRequest(int customerId, int orderId, int productId, String requestType, String reason) {
            createCalled = true;
            lastCustomerId = customerId;
            lastType = requestType;
            return 55;
        }
    }

    private static class Harness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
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
                        if ("sendRedirect".equals(method.getName())) {
                            redirectedTo.set((String) args[0]);
                        }
                        return null;
                    });
        }
    }
}
