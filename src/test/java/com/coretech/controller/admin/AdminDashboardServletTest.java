package com.coretech.controller.admin;

import com.coretech.dao.DashboardReportDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AdminDashboardServletTest {

    private User user(int id, String role) {
        return new User(id, 1, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_nonAdminBi403KhiExportCsv_vaAdminXuatCsvUtf8BomThanhCong() throws Exception {
        StubReportDAO dao = new StubReportDAO();

        // WAREHOUSE / SALES / CUSTOMER thử export=csv -> 403
        for (String role : new String[]{"WAREHOUSE", "SALES", "CUSTOMER"}) {
            Map<String, Object> sess = new HashMap<>();
            sess.put("currentUser", user(2, role));
            Harness h = new Harness(Map.of("export", "csv"), sess);
            new AdminDashboardServlet(dao).doGet(h.request, h.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, h.status.get(), role + " phải bị 403 khi export=csv");
            assertTrue(h.body.toString().isEmpty());
        }

        // ADMIN export=csv -> text/csv + UTF-8 BOM + Content-Disposition
        Map<String, Object> adminSess = new HashMap<>();
        adminSess.put("currentUser", user(1, "ADMIN"));
        Harness hCsv = new Harness(Map.of("export", "csv", "range", "all"), adminSess);
        new AdminDashboardServlet(dao).doGet(hCsv.request, hCsv.response);
        assertEquals("text/csv; charset=UTF-8", hCsv.contentType.get());
        assertTrue(String.valueOf(hCsv.headers.get("Content-Disposition")).contains("coretech-revenue-report.csv"));
        assertTrue(hCsv.body.toString().startsWith("\uFEFF"));
        assertTrue(hCsv.body.toString().contains("BAO CAO DOANH THU CORETECH"));

        // ADMIN gửi fromDate > toDate -> báo lỗi tiếng Việt rõ ràng, không văng 500
        Harness hBadRange = new Harness(Map.of("fromDate", "2026-12-20", "toDate", "2026-12-01"), adminSess);
        assertDoesNotThrow(() -> new AdminDashboardServlet(dao).doGet(hBadRange.request, hBadRange.response));
        assertEquals("/WEB-INF/views/admin/dashboard.jsp", hBadRange.forwardedTo.get());
        assertNotNull(hBadRange.reqAttrs.get("error"));
    }

    private static class StubReportDAO extends DashboardReportDAO {
        @Override
        public DashboardReport loadReport(LocalDate fromDate, LocalDate toDate) {
            Order o = new Order(1, 5, 2, null, Order.CHANNEL_ONLINE, Order.STATUS_COMPLETED,
                    "HCM", LocalDateTime.of(2026, 12, 10, 9, 0));
            o.setCustomerName("Nguyễn Văn An");
            o.setTotalAmount(new BigDecimal("1000000"));
            o.setFinalAmount(new BigDecimal("1000000"));
            o.setPaymentStatus(Order.PAYMENT_STATUS_PAID);
            return DashboardReportDAO.summarizeOrders(List.of(o), fromDate, toDate);
        }
    }

    private static class Harness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final Map<String, String> headers = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicReference<String> contentType = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
        final StringWriter body = new StringWriter();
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
            PrintWriter pw = new PrintWriter(body);
            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HttpServletResponse.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "sendRedirect": redirectedTo.set((String) args[0]); return null;
                            case "setStatus": status.set((Integer) args[0]); return null;
                            case "setContentType": contentType.set((String) args[0]); return null;
                            case "setHeader": headers.put((String) args[0], (String) args[1]); return null;
                            case "getWriter": return pw;
                            default: return null;
                        }
                    });
        }
    }
}
