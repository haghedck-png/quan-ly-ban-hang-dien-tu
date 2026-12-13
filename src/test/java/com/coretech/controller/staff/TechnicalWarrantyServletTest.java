package com.coretech.controller.staff;

import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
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

// Kiểm thử đơn vị TechnicalWarrantyServlet (RBAC 302/403/200, lọc, xem chi tiết, chuyển trạng thái lấy techStaffId từ session, chống văng 500)
class TechnicalWarrantyServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 4, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_chuaDangNhap302_customerSalesWarehouse403_technicalVaAdmin200() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();

        // Chưa đăng nhập -> 302 login
        ServletHarness hGuest = new ServletHarness(Map.of(), new HashMap<>());
        new TechnicalWarrantyServlet(dao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        ServletHarness hGuestPost = new ServletHarness(
                Map.of("requestId", "1", "nextStatus", "PROCESSING"), new HashMap<>());
        new TechnicalWarrantyServlet(dao).doPost(hGuestPost.request, hGuestPost.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuestPost.redirectedTo.get());
        assertFalse(dao.updateCalled);

        // CUSTOMER, SALES, WAREHOUSE -> 403 cả GET và POST
        for (String role : new String[]{"CUSTOMER", "SALES", "WAREHOUSE"}) {
            ServletHarness hGet = new ServletHarness(Map.of(), sessionWith(userWithRole(2, role)));
            new TechnicalWarrantyServlet(dao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get(), role + " phải bị 403 ở doGet");
            assertEquals("/WEB-INF/views/common/403.jsp", hGet.forwardedTo.get());

            ServletHarness hPost = new ServletHarness(
                    Map.of("requestId", "1", "nextStatus", "PROCESSING"), sessionWith(userWithRole(2, role)));
            new TechnicalWarrantyServlet(dao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get(), role + " phải bị 403 ở doPost");
            assertEquals("/WEB-INF/views/common/403.jsp", hPost.forwardedTo.get());
            assertFalse(dao.updateCalled);
        }

        // TECHNICAL và ADMIN -> 200 forward technical.jsp
        for (String role : new String[]{"TECHNICAL", "ADMIN"}) {
            ServletHarness hOk = new ServletHarness(Map.of(), sessionWith(userWithRole(4, role)));
            new TechnicalWarrantyServlet(dao).doGet(hOk.request, hOk.response);
            assertEquals(200, hOk.status.get());
            assertEquals("/WEB-INF/views/staff/technical.jsp", hOk.forwardedTo.get());
            assertEquals("ADMIN".equals(role), hOk.reqAttrs.get("isAdmin"));
        }
    }

    @Test
    void doGet_locCatKeyword100KyTuWhitelistTotalItems0VaXemChiTietPhieu() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();
        WarrantyRequest wr1 = new WarrantyRequest(1, 3, 5, 4, WarrantyRequest.TYPE_WARRANTY,
                "Máy tự tắt nguồn", WarrantyRequest.STATUS_PROCESSING, LocalDateTime.of(2026, 11, 20, 9, 30));
        wr1.setCustomerName("Nguyễn Văn An");
        wr1.setProductName("Lenovo LOQ 15IRH8");
        wr1.setUnitPrice(new BigDecimal("25890000"));
        dao.byId.put(1, wr1);
        dao.totalCount = 0;

        String longKw = "a".repeat(135);
        ServletHarness h = new ServletHarness(
                Map.of("keyword", longKw, "status", "PROCESSING", "requestType", "INVALID_TYPE", "id", "1"),
                sessionWith(userWithRole(4, "TECHNICAL")));
        new TechnicalWarrantyServlet(dao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/staff/technical.jsp", h.forwardedTo.get());
        assertEquals(100, dao.lastCountKeyword.length(), "Keyword phải bị cắt gọn còn 100 ký tự");
        assertEquals("PROCESSING", dao.lastCountStatus);
        assertEquals("", dao.lastCountType, "requestType ngoài whitelist phải về rỗng");
        assertFalse(dao.findFilteredCalled, "totalItems == 0 phải bỏ qua findFiltered");
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertSame(wr1, h.reqAttrs.get("selectedRequest"));
        assertEquals("20/11/2026 09:30", h.reqAttrs.get("selectedRequestDate"));
    }

    @Test
    void doGet_hoTroBoLocStatusClosedChoLichSuBaoHanh() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();
        dao.totalCount = 0;

        ServletHarness h = new ServletHarness(
                Map.of("status", "CLOSED"),
                sessionWith(userWithRole(4, "TECHNICAL")));
        new TechnicalWarrantyServlet(dao).doGet(h.request, h.response);

        assertEquals(200, h.status.get());
        assertEquals("CLOSED", dao.lastCountStatus);
        assertEquals("CLOSED", h.reqAttrs.get("filterStatus"));
    }

    @Test
    void doPost_chuyenTrangThaiLayTechStaffIdTuSession_boQuaThamSoGiaMaoVaXuLyLoiKhongVang500() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();

        // 1. Gửi kèm techStaffId=999 giả mạo trên form -> Servlet PHẢI lấy userId=4 từ session
        Map<String, Object> techSession = sessionWith(userWithRole(4, "TECHNICAL"));
        ServletHarness hValid = new ServletHarness(
                Map.of("requestId", "2", "nextStatus", "PROCESSING", "techStaffId", "999"),
                techSession);
        new TechnicalWarrantyServlet(dao).doPost(hValid.request, hValid.response);
        assertEquals("/QLBHDT/staff/technical?id=2&message=updated", hValid.redirectedTo.get());
        assertTrue(dao.updateCalled);
        assertEquals(2, dao.lastRequestId);
        assertEquals(WarrantyRequest.STATUS_PROCESSING, dao.lastNextStatus);
        assertEquals(4, dao.lastTechStaffId, "Phải lấy techStaffId từ session, bỏ qua form param");
        assertNotNull(techSession.get(TechnicalWarrantyServlet.SESSION_FLASH_SUCCESS_KEY));

        // 2. Chặn trạng thái đích không hợp lệ (ví dụ RECEIVED quay ngược hoặc HACKED)
        dao.updateCalled = false;
        ServletHarness hBadStatus = new ServletHarness(
                Map.of("requestId", "2", "nextStatus", "RECEIVED"),
                sessionWith(userWithRole(4, "TECHNICAL")));
        new TechnicalWarrantyServlet(dao).doPost(hBadStatus.request, hBadStatus.response);
        assertEquals("/QLBHDT/staff/technical?id=2&error=invalid_status", hBadStatus.redirectedTo.get());
        assertFalse(dao.updateCalled);

        // 3. Mã phiếu không hợp lệ -> invalid_request
        ServletHarness hBadId = new ServletHarness(
                Map.of("requestId", "abc", "nextStatus", "DONE"),
                sessionWith(userWithRole(4, "TECHNICAL")));
        new TechnicalWarrantyServlet(dao).doPost(hBadId.request, hBadId.response);
        assertEquals("/QLBHDT/staff/technical?error=invalid_request", hBadId.redirectedTo.get());
        assertFalse(dao.updateCalled);

        // 4. WarrantyBusinessException -> flash error + redirect error=business
        dao.throwOnUpdate = new WarrantyDAO.WarrantyBusinessException("Phiếu #2 đã ở trạng thái kết thúc.");
        Map<String, Object> bizSession = sessionWith(userWithRole(4, "TECHNICAL"));
        ServletHarness hBiz = new ServletHarness(
                Map.of("requestId", "2", "nextStatus", "DONE"), bizSession);
        new TechnicalWarrantyServlet(dao).doPost(hBiz.request, hBiz.response);
        assertEquals("/QLBHDT/staff/technical?id=2&error=business", hBiz.redirectedTo.get());
        assertEquals("Phiếu #2 đã ở trạng thái kết thúc.",
                bizSession.get(TechnicalWarrantyServlet.SESSION_FLASH_ERROR_KEY));

        // 5. PersistenceException -> không văng HTTP 500 ở cả doPost và doGet
        dao.throwOnUpdate = new PersistenceException("Simulated DB failure");
        ServletHarness hDbPost = new ServletHarness(
                Map.of("requestId", "2", "nextStatus", "DONE"), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new TechnicalWarrantyServlet(dao).doPost(hDbPost.request, hDbPost.response));
        assertEquals("/QLBHDT/staff/technical?id=2&error=system_error", hDbPost.redirectedTo.get());

        dao.throwOnRead = new PersistenceException("Simulated DB failure");
        ServletHarness hDbGet = new ServletHarness(Map.of(), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new TechnicalWarrantyServlet(dao).doGet(hDbGet.request, hDbGet.response));
        assertEquals("/WEB-INF/views/staff/technical.jsp", hDbGet.forwardedTo.get());
        assertNotNull(hDbGet.reqAttrs.get("error"));
    }

    @Test
    void doPost_technicalBiChanTrenReturnBasicVaReturnComplex_adminDuocXuLy() throws Exception {
        StubWarrantyDAO dao = new StubWarrantyDAO();
        WarrantyRequest retBasic = new WarrantyRequest(10, 2, 5, null, WarrantyRequest.TYPE_RETURN_BASIC,
                "Đổi trả cơ bản", WarrantyRequest.STATUS_RECEIVED, LocalDateTime.now());
        WarrantyRequest retComplex = new WarrantyRequest(11, 2, 5, null, WarrantyRequest.TYPE_RETURN_COMPLEX,
                "Khiếu nại phức tạp", WarrantyRequest.STATUS_RECEIVED, LocalDateTime.now());
        dao.byId.put(10, retBasic);
        dao.byId.put(11, retComplex);

        Map<String, Object> techSession1 = sessionWith(userWithRole(4, "TECHNICAL"));
        ServletHarness h1 = new ServletHarness(Map.of("requestId", "10", "nextStatus", "PROCESSING"), techSession1);
        new TechnicalWarrantyServlet(dao).doPost(h1.request, h1.response);
        assertEquals("/QLBHDT/staff/technical?id=10&error=forbidden_type", h1.redirectedTo.get());
        assertFalse(dao.updateCalled);

        Map<String, Object> techSession2 = sessionWith(userWithRole(4, "TECHNICAL"));
        ServletHarness h2 = new ServletHarness(Map.of("requestId", "11", "nextStatus", "PROCESSING"), techSession2);
        new TechnicalWarrantyServlet(dao).doPost(h2.request, h2.response);
        assertEquals("/QLBHDT/staff/technical?id=11&error=forbidden_type", h2.redirectedTo.get());
        assertFalse(dao.updateCalled);

        // ADMIN vẫn xử lý được
        Map<String, Object> adminSession = sessionWith(userWithRole(1, "ADMIN"));
        ServletHarness hAdmin = new ServletHarness(Map.of("requestId", "11", "nextStatus", "PROCESSING"), adminSession);
        new TechnicalWarrantyServlet(dao).doPost(hAdmin.request, hAdmin.response);
        assertEquals("/QLBHDT/staff/technical?id=11&message=updated", hAdmin.redirectedTo.get());
        assertTrue(dao.updateCalled);
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("currentUser", user);
        return attrs;
    }

    private static class StubWarrantyDAO extends WarrantyDAO {
        final Map<Integer, WarrantyRequest> byId = new HashMap<>();
        long totalCount = 1;
        String lastCountKeyword;
        String lastCountStatus;
        String lastCountType;
        boolean findFilteredCalled;
        boolean updateCalled;
        int lastRequestId;
        String lastNextStatus;
        int lastTechStaffId;
        RuntimeException throwOnRead;
        RuntimeException throwOnUpdate;

        @Override
        public Map<String, Long> countSummary() {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return Map.of("ALL", totalCount,
                    WarrantyRequest.STATUS_RECEIVED, 1L,
                    WarrantyRequest.STATUS_PROCESSING, 1L);
        }

        @Override
        public long countFiltered(String keyword, String status, String requestType) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            lastCountKeyword = keyword;
            lastCountStatus = status;
            lastCountType = requestType;
            return totalCount;
        }

        @Override
        public List<WarrantyRequest> findFiltered(String keyword, String status, String requestType,
                                                  int page, int pageSize) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            findFilteredCalled = true;
            return List.copyOf(byId.values());
        }

        @Override
        public WarrantyRequest findById(int requestId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(requestId);
        }

        @Override
        public boolean updateStatus(int requestId, String nextStatus, int techStaffId) {
            updateCalled = true;
            lastRequestId = requestId;
            lastNextStatus = nextStatus;
            lastTechStaffId = techStaffId;
            if (throwOnUpdate != null) {
                throw throwOnUpdate;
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
