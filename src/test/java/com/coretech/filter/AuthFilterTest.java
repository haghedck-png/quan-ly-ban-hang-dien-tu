package com.coretech.filter;

import com.coretech.entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị logic nhận diện đường dẫn, phân quyền và hành vi doFilter của AuthFilter
class AuthFilterTest {

    @Test
    void isAdminPath_nhanDienDungCaKhongCoDauGachCheoCuoi() {
        assertTrue(AuthFilter.isAdminPath("/admin"));
        assertTrue(AuthFilter.isAdminPath("/admin/"));
        assertTrue(AuthFilter.isAdminPath("/admin/dashboard"));
        assertTrue(AuthFilter.isAdminPath("/admin/products/edit"));

        assertFalse(AuthFilter.isAdminPath("/administrator"));
        assertFalse(AuthFilter.isAdminPath("/staff"));
        assertFalse(AuthFilter.isAdminPath("/home"));
        assertFalse(AuthFilter.isAdminPath(null));
    }

    @Test
    void isStaffPath_nhanDienDungCaKhongCoDauGachCheoCuoi() {
        assertTrue(AuthFilter.isStaffPath("/staff"));
        assertTrue(AuthFilter.isStaffPath("/staff/"));
        assertTrue(AuthFilter.isStaffPath("/staff/dashboard"));
        assertTrue(AuthFilter.isStaffPath("/staff/orders"));

        assertFalse(AuthFilter.isStaffPath("/staffing"));
        assertFalse(AuthFilter.isStaffPath("/admin"));
        assertFalse(AuthFilter.isStaffPath(null));
    }

    @Test
    void isAuthenticatedUserPath_nhanDienCheckoutProfileOrders() {
        assertTrue(AuthFilter.isAuthenticatedUserPath("/checkout"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/checkout/confirm"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/profile"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/profile/edit"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/orders"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/orders/123"));

        assertFalse(AuthFilter.isAuthenticatedUserPath("/order-tracking"));
        assertFalse(AuthFilter.isAuthenticatedUserPath("/cart"));
        assertFalse(AuthFilter.isAuthenticatedUserPath("/home"));
        assertFalse(AuthFilter.isAuthenticatedUserPath(null));

        assertTrue(AuthFilter.isAuthenticatedUserPath("/reviews"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/warranty-requests"));
        assertTrue(AuthFilter.isAuthenticatedUserPath("/consultations"));
        assertTrue(AuthFilter.isSalesPath("/staff/returns"));
        assertTrue(AuthFilter.isSalesPath("/staff/consultations"));
        assertTrue(AuthFilter.hasAccess("/admin/reviews", "ADMIN"));
        assertFalse(AuthFilter.hasAccess("/admin/reviews", "SALES"));
        assertFalse(AuthFilter.hasAccess("/admin/reviews", "CUSTOMER"));
        assertTrue(AuthFilter.hasAccess("/staff/returns", "ADMIN"));
        assertTrue(AuthFilter.hasAccess("/staff/returns", "SALES"));
        assertFalse(AuthFilter.hasAccess("/staff/returns", "TECHNICAL"));
        assertFalse(AuthFilter.hasAccess("/staff/returns", "WAREHOUSE"));
        assertFalse(AuthFilter.hasAccess("/staff/returns", "CUSTOMER"));
        assertTrue(AuthFilter.hasAccess("/staff/consultations", "ADMIN"));
        assertTrue(AuthFilter.hasAccess("/staff/consultations", "SALES"));
        assertFalse(AuthFilter.hasAccess("/staff/consultations", "TECHNICAL"));
        assertFalse(AuthFilter.hasAccess("/staff/consultations", "WAREHOUSE"));
        assertFalse(AuthFilter.hasAccess("/staff/consultations", "CUSTOMER"));
        assertTrue(AuthFilter.hasAccess("/reviews", "CUSTOMER"));
        assertTrue(AuthFilter.hasAccess("/warranty-requests", "CUSTOMER"));
        assertTrue(AuthFilter.hasAccess("/consultations", "CUSTOMER"));
        assertFalse(AuthFilter.hasAccess("/reviews", null));
        assertFalse(AuthFilter.hasAccess("/warranty-requests", null));
        assertFalse(AuthFilter.hasAccess("/consultations", null));
    }

    @Test
    void hasAccess_khuVucAdmin_chiChoPhepAdmin() {
        for (String path : new String[]{"/admin", "/admin/dashboard", "/admin/users", "/admin/promotions"}) {
            assertTrue(AuthFilter.hasAccess(path, "ADMIN"));

            assertFalse(AuthFilter.hasAccess(path, "SALES"));
            assertFalse(AuthFilter.hasAccess(path, "WAREHOUSE"));
            assertFalse(AuthFilter.hasAccess(path, "TECHNICAL"));
            assertFalse(AuthFilter.hasAccess(path, "CUSTOMER"));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
            assertFalse(AuthFilter.hasAccess(path, ""));
            assertFalse(AuthFilter.hasAccess(path, null));
        }
    }

    @Test
    void hasAccess_khuVucStaff_choPhepNhanVienVaAdmin_chanCustomer() {
        for (String path : new String[]{"/staff", "/staff/dashboard", "/staff/catalog"}) {
            assertTrue(AuthFilter.hasAccess(path, "ADMIN"));
            assertTrue(AuthFilter.hasAccess(path, "SALES"));
            assertTrue(AuthFilter.hasAccess(path, "WAREHOUSE"));
            assertTrue(AuthFilter.hasAccess(path, "TECHNICAL"));

            assertFalse(AuthFilter.hasAccess(path, "CUSTOMER"));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
            assertFalse(AuthFilter.hasAccess(path, null));
        }
    }

    @Test
    void hasAccess_khuVucWarehouse_chiChoPhepAdminVaWarehouse_chanSalesTechnicalCustomer() {
        for (String path : new String[]{"/staff/warehouse", "/staff/warehouse/receipts"}) {
            assertTrue(AuthFilter.hasAccess(path, "ADMIN"));
            assertTrue(AuthFilter.hasAccess(path, "WAREHOUSE"));

            assertFalse(AuthFilter.hasAccess(path, "SALES"));
            assertFalse(AuthFilter.hasAccess(path, "TECHNICAL"));
            assertFalse(AuthFilter.hasAccess(path, "CUSTOMER"));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
            assertFalse(AuthFilter.hasAccess(path, null));
        }
    }

    @Test
    void hasAccess_khuVucSales_chiChoPhepAdminVaSales_chanWarehouseTechnicalCustomer() {
        for (String path : new String[]{"/staff/sales", "/staff/sales/orders"}) {
            assertTrue(AuthFilter.hasAccess(path, "ADMIN"));
            assertTrue(AuthFilter.hasAccess(path, "SALES"));

            assertFalse(AuthFilter.hasAccess(path, "WAREHOUSE"));
            assertFalse(AuthFilter.hasAccess(path, "TECHNICAL"));
            assertFalse(AuthFilter.hasAccess(path, "CUSTOMER"));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
            assertFalse(AuthFilter.hasAccess(path, null));
        }
    }

    @Test
    void isTechnicalPathVaHasAccess_chiChoPhepAdminVaTechnical_chanSalesWarehouseCustomer() {
        assertTrue(AuthFilter.isTechnicalPath("/staff/technical"));
        assertTrue(AuthFilter.isTechnicalPath("/staff/technical/"));
        assertTrue(AuthFilter.isTechnicalPath("/staff/technical/detail"));
        assertFalse(AuthFilter.isTechnicalPath("/staff/technically"));
        assertFalse(AuthFilter.isTechnicalPath("/staff/dashboard"));
        assertFalse(AuthFilter.isTechnicalPath(null));

        for (String path : new String[]{"/staff/technical", "/staff/technical/requests"}) {
            assertTrue(AuthFilter.hasAccess(path, "ADMIN"));
            assertTrue(AuthFilter.hasAccess(path, "TECHNICAL"));

            assertFalse(AuthFilter.hasAccess(path, "SALES"));
            assertFalse(AuthFilter.hasAccess(path, "WAREHOUSE"));
            assertFalse(AuthFilter.hasAccess(path, "CUSTOMER"));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
            assertFalse(AuthFilter.hasAccess(path, null));
        }
    }

    @Test
    void hasAccess_checkoutProfileOrders_choPhepMoiRoleHopLeDaDangNhap() {
        String[] paths = {"/checkout", "/profile", "/orders", "/orders/my-orders"};
        String[] validRoles = {"ADMIN", "SALES", "WAREHOUSE", "TECHNICAL", "CUSTOMER"};

        for (String path : paths) {
            for (String role : validRoles) {
                assertTrue(AuthFilter.hasAccess(path, role),
                        "Role " + role + " phải được phép vào " + path);
            }
            assertFalse(AuthFilter.hasAccess(path, null));
            assertFalse(AuthFilter.hasAccess(path, ""));
            assertFalse(AuthFilter.hasAccess(path, "ACCOUNTANT"));
        }
    }

    @Test
    void isValidInternalPath_chiChapNhanDuongDanNoiBoAnToan() {
        assertTrue(AuthFilter.isValidInternalPath("/admin/dashboard"));
        assertTrue(AuthFilter.isValidInternalPath("/orders/123?page=1"));
        assertTrue(AuthFilter.isValidInternalPath("/checkout"));

        assertFalse(AuthFilter.isValidInternalPath("https://evil.example.com"));
        assertFalse(AuthFilter.isValidInternalPath("//evil.example.com"));
        assertFalse(AuthFilter.isValidInternalPath("/\\evil.example.com"));
        assertFalse(AuthFilter.isValidInternalPath("admin/dashboard"));
        assertFalse(AuthFilter.isValidInternalPath("/admin\r\nSet-Cookie:a=1"));
        assertFalse(AuthFilter.isValidInternalPath(""));
        assertFalse(AuthFilter.isValidInternalPath(null));
    }

    @Test
    void buildInternalRequestPath_ghepServletPathVaPathInfoChinhXac() {
        assertEquals("/admin/dashboard", AuthFilter.buildInternalRequestPath("/admin/dashboard", null));
        assertEquals("/orders/42", AuthFilter.buildInternalRequestPath("/orders", "/42"));
    }

    @Test
    void doFilter_chuaDangNhap_luuRedirectAfterLoginVaChuyenVeLogin() throws Exception {
        FilterHarness h = new FilterHarness("/QLBHDT_war_exploded", "/admin/dashboard", null, null);
        new AuthFilter().doFilter(h.request, h.response, h.chain);

        assertEquals("no-cache, no-store, must-revalidate", h.headers.get("Cache-Control"));
        assertEquals("no-cache", h.headers.get("Pragma"));
        assertEquals(0L, h.dateHeaders.get("Expires"));
        assertEquals("/admin/dashboard", h.sessionAttrs.get("redirectAfterLogin"));
        assertEquals("/QLBHDT_war_exploded/login?error=login_required", h.redirectedTo.get());
        assertFalse(h.chainCalled.get());
    }

    @Test
    void doFilter_customerVaoAdmin_tra403VaForward403Jsp_khongChuyenVeLogin() throws Exception {
        User customer = new User();
        customer.setUsername("khach01");
        customer.setRoleName("CUSTOMER");

        FilterHarness h = new FilterHarness("/QLBHDT_war_exploded", "/admin", null, customer);
        new AuthFilter().doFilter(h.request, h.response, h.chain);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, h.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", h.forwardedTo.get());
        assertNull(h.redirectedTo.get());
        assertFalse(h.chainCalled.get());
    }

    @Test
    void doFilter_salesVaoAdminBi403_nhungVaoStaffDuocChoPhep() throws Exception {
        User sales = new User();
        sales.setUsername("sales01");
        sales.setRoleName("SALES");

        FilterHarness hAdmin = new FilterHarness("/QLBHDT", "/admin/dashboard", null, sales);
        new AuthFilter().doFilter(hAdmin.request, hAdmin.response, hAdmin.chain);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, hAdmin.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", hAdmin.forwardedTo.get());
        assertFalse(hAdmin.chainCalled.get());

        FilterHarness hStaff = new FilterHarness("/QLBHDT", "/staff", null, sales);
        new AuthFilter().doFilter(hStaff.request, hStaff.response, hStaff.chain);
        assertTrue(hStaff.chainCalled.get());
        assertNull(hStaff.forwardedTo.get());
        assertNull(hStaff.redirectedTo.get());
    }

    @Test
    void doFilter_technicalPath_chuaDangNhap302_salesWarehouseCustomer403_technicalVaAdminQuaDuoc() throws Exception {
        FilterHarness hGuest = new FilterHarness("/QLBHDT", "/staff/technical", null, null);
        new AuthFilter().doFilter(hGuest.request, hGuest.response, hGuest.chain);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());
        assertEquals("/staff/technical", hGuest.sessionAttrs.get("redirectAfterLogin"));
        assertFalse(hGuest.chainCalled.get());

        for (String deniedRole : new String[]{"SALES", "WAREHOUSE", "CUSTOMER"}) {
            User denied = new User();
            denied.setUsername(deniedRole.toLowerCase());
            denied.setRoleName(deniedRole);

            FilterHarness hDenied = new FilterHarness("/QLBHDT", "/staff/technical", null, denied);
            new AuthFilter().doFilter(hDenied.request, hDenied.response, hDenied.chain);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hDenied.status.get(), deniedRole + " phải bị 403");
            assertEquals("/WEB-INF/views/common/403.jsp", hDenied.forwardedTo.get());
            assertFalse(hDenied.chainCalled.get());
        }

        for (String allowedRole : new String[]{"TECHNICAL", "ADMIN"}) {
            User allowed = new User();
            allowed.setUsername(allowedRole.toLowerCase());
            allowed.setRoleName(allowedRole);

            FilterHarness hAllowed = new FilterHarness("/QLBHDT", "/staff/technical", null, allowed);
            new AuthFilter().doFilter(hAllowed.request, hAllowed.response, hAllowed.chain);
            assertTrue(hAllowed.chainCalled.get(), allowedRole + " phải qua được /staff/technical");
            assertNull(hAllowed.forwardedTo.get());
            assertNull(hAllowed.redirectedTo.get());
        }
    }

    @Test
    void doFilter_adminVaoCaAdminVaStaffDeuDuocChoPhep() throws Exception {
        User admin = new User();
        admin.setUsername("admin");
        admin.setRoleName("ADMIN");

        for (String servletPath : new String[]{"/admin", "/admin/dashboard", "/staff", "/staff/dashboard", "/staff/technical", "/orders"}) {
            FilterHarness h = new FilterHarness("/QLBHDT_war_exploded", servletPath, null, admin);
            new AuthFilter().doFilter(h.request, h.response, h.chain);
            assertTrue(h.chainCalled.get(), "ADMIN phải qua được " + servletPath);
            assertEquals("no-cache, no-store, must-revalidate", h.headers.get("Cache-Control"));
        }
    }

    // Khung giả lập tối giản HttpServletRequest/HttpServletResponse bằng JDK Proxy
    private static class FilterHarness {
        final Map<String, Object> sessionAttrs = new HashMap<>();
        final Map<String, String> headers = new HashMap<>();
        final Map<String, Long> dateHeaders = new HashMap<>();
        final AtomicInteger status = new AtomicInteger(200);
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicBoolean chainCalled = new AtomicBoolean(false);

        final HttpServletRequest request;
        final HttpServletResponse response;
        final FilterChain chain;

        FilterHarness(String contextPath, String servletPath, String pathInfo, User currentUser) {
            if (currentUser != null) {
                sessionAttrs.put("currentUser", currentUser);
            }
            AtomicBoolean hasSession = new AtomicBoolean(currentUser != null);

            HttpSession sessionProxy = (HttpSession) Proxy.newProxyInstance(
                    FilterHarness.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getAttribute" -> sessionAttrs.get((String) args[0]);
                        case "setAttribute" -> {
                            sessionAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "removeAttribute" -> {
                            sessionAttrs.remove((String) args[0]);
                            yield null;
                        }
                        default -> null;
                    }
            );

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    FilterHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getContextPath" -> contextPath;
                        case "getServletPath" -> servletPath;
                        case "getPathInfo" -> pathInfo;
                        case "getQueryString" -> null;
                        case "getSession" -> {
                            boolean create = args == null || args.length == 0 || Boolean.TRUE.equals(args[0]);
                            if (hasSession.get() || create) {
                                hasSession.set(true);
                                yield sessionProxy;
                            }
                            yield null;
                        }
                        case "getRequestDispatcher" -> {
                            String target = (String) args[0];
                            yield (RequestDispatcher) Proxy.newProxyInstance(
                                    FilterHarness.class.getClassLoader(),
                                    new Class<?>[]{RequestDispatcher.class},
                                    (dp, dm, da) -> {
                                        if ("forward".equals(dm.getName())) {
                                            forwardedTo.set(target);
                                        }
                                        return null;
                                    }
                            );
                        }
                        default -> null;
                    }
            );

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    FilterHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setHeader" -> {
                            headers.put((String) args[0], (String) args[1]);
                            yield null;
                        }
                        case "setDateHeader" -> {
                            dateHeaders.put((String) args[0], ((Number) args[1]).longValue());
                            yield null;
                        }
                        case "setStatus" -> {
                            status.set((Integer) args[0]);
                            yield null;
                        }
                        case "sendRedirect" -> {
                            redirectedTo.set((String) args[0]);
                            yield null;
                        }
                        default -> null;
                    }
            );

            this.chain = (req, res) -> chainCalled.set(true);
        }
    }
}
