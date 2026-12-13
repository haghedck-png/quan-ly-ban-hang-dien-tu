package com.coretech.controller.staff;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.dao.PromotionDAO;
import com.coretech.dao.SupplierDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import com.coretech.entity.Promotion;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class StaffCatalogServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 2, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_guest302_customer403_internalRoles200() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        StubPromotionDAO prDao = new StubPromotionDAO();
        StubSupplierDAO sDao = new StubSupplierDAO();
        StaffCatalogServlet servlet = new StaffCatalogServlet(pDao, cDao, prDao, sDao);

        ServletHarness guest = new ServletHarness(Map.of(), new HashMap<>());
        servlet.doGet(guest.request, guest.response);
        assertEquals("/QLBHDT/login?error=login_required", guest.redirectedTo.get());

        ServletHarness customer = new ServletHarness(Map.of(), sessionWith(userWithRole(10, "CUSTOMER")));
        servlet.doGet(customer.request, customer.response);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, customer.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", customer.forwardedTo.get());

        for (String role : new String[]{"SALES", "WAREHOUSE", "TECHNICAL", "ADMIN"}) {
            ServletHarness ok = new ServletHarness(Map.of("tab", "products", "keyword", "Lenovo"),
                    sessionWith(userWithRole(2, role)));
            servlet.doGet(ok.request, ok.response);
            assertEquals(200, ok.status.get(), role + " phải truy cập được /staff/catalog");
            assertEquals("/WEB-INF/views/staff/catalog.jsp", ok.forwardedTo.get());
            assertEquals("products", ok.reqAttrs.get("activeTab"));
        }
    }

    @Test
    void tabAuthorization_phanQuyenTabTheoVaiTro() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        StubPromotionDAO prDao = new StubPromotionDAO();
        StubSupplierDAO sDao = new StubSupplierDAO();
        StaffCatalogServlet servlet = new StaffCatalogServlet(pDao, cDao, prDao, sDao);

        // SALES: allowed on promotions, redirected on suppliers
        ServletHarness salesPromo = new ServletHarness(Map.of("tab", "promotions"), sessionWith(userWithRole(2, "SALES")));
        servlet.doGet(salesPromo.request, salesPromo.response);
        assertEquals("/WEB-INF/views/staff/catalog.jsp", salesPromo.forwardedTo.get());
        assertEquals("promotions", salesPromo.reqAttrs.get("activeTab"));
        assertEquals("active", prDao.lastStatusFilter);

        ServletHarness salesSup = new ServletHarness(Map.of("tab", "suppliers"), sessionWith(userWithRole(2, "SALES")));
        servlet.doGet(salesSup.request, salesSup.response);
        assertEquals("/QLBHDT/staff/catalog?tab=products", salesSup.redirectedTo.get());

        // WAREHOUSE: allowed on suppliers, redirected on promotions
        ServletHarness whSup = new ServletHarness(Map.of("tab", "suppliers", "keyword", "FPT"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        servlet.doGet(whSup.request, whSup.response);
        assertEquals("/WEB-INF/views/staff/catalog.jsp", whSup.forwardedTo.get());
        assertEquals("suppliers", whSup.reqAttrs.get("activeTab"));
        assertEquals("FPT", sDao.lastKeyword);

        ServletHarness whPromo = new ServletHarness(Map.of("tab", "promotions"), sessionWith(userWithRole(3, "WAREHOUSE")));
        servlet.doGet(whPromo.request, whPromo.response);
        assertEquals("/QLBHDT/staff/catalog?tab=products", whPromo.redirectedTo.get());

        // TECHNICAL: redirected on both promotions and suppliers
        ServletHarness techPromo = new ServletHarness(Map.of("tab", "promotions"), sessionWith(userWithRole(4, "TECHNICAL")));
        servlet.doGet(techPromo.request, techPromo.response);
        assertEquals("/QLBHDT/staff/catalog?tab=products", techPromo.redirectedTo.get());

        ServletHarness techSup = new ServletHarness(Map.of("tab", "suppliers"), sessionWith(userWithRole(4, "TECHNICAL")));
        servlet.doGet(techSup.request, techSup.response);
        assertEquals("/QLBHDT/staff/catalog?tab=products", techSup.redirectedTo.get());

        // ADMIN: allowed on both promotions and suppliers
        ServletHarness adminPromo = new ServletHarness(Map.of("tab", "promotions"), sessionWith(userWithRole(1, "ADMIN")));
        servlet.doGet(adminPromo.request, adminPromo.response);
        assertEquals("/WEB-INF/views/staff/catalog.jsp", adminPromo.forwardedTo.get());
        assertEquals("promotions", adminPromo.reqAttrs.get("activeTab"));

        ServletHarness adminSup = new ServletHarness(Map.of("tab", "suppliers"), sessionWith(userWithRole(1, "ADMIN")));
        servlet.doGet(adminSup.request, adminSup.response);
        assertEquals("/WEB-INF/views/staff/catalog.jsp", adminSup.forwardedTo.get());
        assertEquals("suppliers", adminSup.reqAttrs.get("activeTab"));
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> s = new HashMap<>();
        s.put("currentUser", user);
        return s;
    }

    private static class StubProductDAO extends ProductDAO {
        @Override
        public long countFiltered(String keyword, Integer categoryId, String status) {
            return 1L;
        }

        @Override
        public List<Product> findFiltered(String keyword, Integer categoryId, String status, int page, int pageSize) {
            Product p = new Product();
            p.setProductId(1);
            p.setProductName("Lenovo LOQ");
            p.setSpecs("i5-13420H / 16GB / RTX 4050");
            p.setPrice(new BigDecimal("25000000"));
            p.setStockQuantity(8);
            p.setAvailable(true);
            return List.of(p);
        }
    }

    private static class StubCategoryDAO extends CategoryDAO {
        @Override
        public List<Category> findAll() {
            return Collections.emptyList();
        }
    }

    private static class StubPromotionDAO extends PromotionDAO {
        String lastStatusFilter;

        @Override
        public List<Promotion> findFiltered(String keyword, String statusFilter) {
            this.lastStatusFilter = statusFilter;
            Promotion pr = new Promotion();
            pr.setPromoId(1);
            pr.setCode("SALE10");
            pr.setDiscountType(Promotion.TYPE_PERCENT);
            pr.setDiscountValue(new BigDecimal("10"));
            pr.setStartDate(LocalDate.now().minusDays(1));
            pr.setEndDate(LocalDate.now().plusDays(10));
            return List.of(pr);
        }
    }

    private static class StubSupplierDAO extends SupplierDAO {
        String lastKeyword;

        @Override
        public List<Supplier> findAll(String keyword) {
            this.lastKeyword = keyword;
            Supplier s = new Supplier();
            s.setSupplierId(1);
            s.setSupplierName("FPT Synnex");
            s.setContactInfo("024-1234-5678");
            return List.of(s);
        }
    }

    private static class ServletHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicInteger status = new AtomicInteger(200);
        final HttpServletRequest request;
        final HttpServletResponse response;

        ServletHarness(Map<String, String> params, Map<String, Object> sessionAttrs) {
            HttpSession session = sessionAttrs.isEmpty() ? null : (HttpSession) Proxy.newProxyInstance(
                    HttpSession.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        if ("getAttribute".equals(method.getName())) return sessionAttrs.get(args[0]);
                        if ("setAttribute".equals(method.getName())) { sessionAttrs.put((String) args[0], args[1]); return null; }
                        return null;
                    });
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HttpServletRequest.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getParameter": return params.get(args[0]);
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
