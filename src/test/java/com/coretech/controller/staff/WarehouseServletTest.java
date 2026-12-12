package com.coretech.controller.staff;

import com.coretech.dao.CategoryDAO;
import com.coretech.dao.WarehouseDAO;
import com.coretech.entity.Category;
import com.coretech.entity.Product;
import com.coretech.entity.StockReceipt;
import com.coretech.entity.Supplier;
import com.coretech.entity.User;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho WarehouseServlet (RBAC 302/403/200, lọc/cắt keyword, nhập/giảm kho PRG, validate & bắt lỗi JPA)
class WarehouseServletTest {

    private User userWithRole(int id, String role) {
        return new User(id, 3, role.toLowerCase(), null, "Test " + role, null, null, true, role);
    }

    @Test
    void rbac_chuaDangNhap302_vaCustomerSalesTechnicalBi403_vaWarehouseAdmin200() throws Exception {
        StubWarehouseDAO wDao = new StubWarehouseDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();

        // Chưa đăng nhập -> 302 login
        ServletHarness hGuest = new ServletHarness(Map.of(), new HashMap<>());
        new WarehouseServlet(wDao, cDao).doGet(hGuest.request, hGuest.response);
        assertEquals("/QLBHDT/login?error=login_required", hGuest.redirectedTo.get());

        // CUSTOMER, SALES, TECHNICAL bị 403 ở cả GET và POST
        for (String role : new String[]{"CUSTOMER", "SALES", "TECHNICAL"}) {
            ServletHarness hGet = new ServletHarness(Map.of(), sessionWith(userWithRole(2, role)));
            new WarehouseServlet(wDao, cDao).doGet(hGet.request, hGet.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hGet.status.get(), role + " phải bị 403 ở doGet");
            assertEquals("/WEB-INF/views/common/403.jsp", hGet.forwardedTo.get());

            ServletHarness hPost = new ServletHarness(
                    Map.of("action", "restock", "productId", "5", "quantity", "5"),
                    sessionWith(userWithRole(2, role)));
            new WarehouseServlet(wDao, cDao).doPost(hPost.request, hPost.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hPost.status.get(), role + " phải bị 403 ở doPost");
            assertFalse(wDao.restockCalled);
        }

        // WAREHOUSE và ADMIN được 200
        for (String role : new String[]{"WAREHOUSE", "ADMIN"}) {
            ServletHarness hOk = new ServletHarness(Map.of(), sessionWith(userWithRole(3, role)));
            new WarehouseServlet(wDao, cDao).doGet(hOk.request, hOk.response);
            assertEquals(200, hOk.status.get());
            assertEquals("/WEB-INF/views/staff/warehouse.jsp", hOk.forwardedTo.get());
        }
    }

    @Test
    void doGet_catKeyword100KyTuVaTotalItems0BoQuaFindInventory() throws Exception {
        StubWarehouseDAO wDao = new StubWarehouseDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();
        wDao.totalCount = 0;

        String longKw = "k".repeat(140);
        ServletHarness h = new ServletHarness(
                Map.of("keyword", longKw, "stockFilter", "out_of_stock", "page", "2"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/staff/warehouse.jsp", h.forwardedTo.get());
        assertEquals(100, wDao.lastKeyword.length());
        assertEquals("out_of_stock", wDao.lastStockFilter);
        assertFalse(wDao.findInventoryCalled, "totalItems == 0 phải bỏ qua gọi findInventoryFiltered");
        assertEquals(1, h.reqAttrs.get("currentPage"));
    }

    @Test
    void doPost_restockVaAdjustDownVaValidateSoLuong() throws Exception {
        StubWarehouseDAO wDao = new StubWarehouseDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();

        // 1. Nhập kho hợp lệ (bỏ qua userId giả từ form, dùng userId=3 từ session)
        Map<String, Object> s1 = sessionWith(userWithRole(3, "WAREHOUSE"));
        ServletHarness hIn = new ServletHarness(
                Map.of("action", "restock", "productId", "5", "quantity", "5", "supplierId", "1", "userId", "999"), s1);
        new WarehouseServlet(wDao, cDao).doPost(hIn.request, hIn.response);
        assertEquals("/QLBHDT/staff/warehouse?message=restocked", hIn.redirectedTo.get());
        assertTrue(wDao.restockCalled);
        assertEquals(3, wDao.lastStaffId);
        assertEquals(5, wDao.lastQty);

        // 2. Giảm kho hợp lệ
        ServletHarness hOut = new ServletHarness(
                Map.of("action", "adjust_down", "productId", "5", "quantity", "2"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doPost(hOut.request, hOut.response);
        assertEquals("/QLBHDT/staff/warehouse?message=adjusted", hOut.redirectedTo.get());
        assertTrue(wDao.adjustDownCalled);

        // 3. Validate số lượng <= 0 hoặc > 10000 -> bị chặn
        wDao.restockCalled = false;
        ServletHarness hZero = new ServletHarness(
                Map.of("action", "restock", "productId", "5", "quantity", "0"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doPost(hZero.request, hZero.response);
        assertEquals("/QLBHDT/staff/warehouse?error=invalid_input", hZero.redirectedTo.get());
        assertFalse(wDao.restockCalled);

        ServletHarness hTooBig = new ServletHarness(
                Map.of("action", "restock", "productId", "5", "quantity", "99999"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doPost(hTooBig.request, hTooBig.response);
        assertEquals("/QLBHDT/staff/warehouse?error=invalid_input", hTooBig.redirectedTo.get());
        assertFalse(wDao.restockCalled);
    }

    @Test
    void doGetVaDoPost_loiNghiepVuVaPersistenceException_khongVang500() throws Exception {
        StubWarehouseDAO wDao = new StubWarehouseDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();

        // Lỗi nghiệp vụ giảm vượt tồn kho -> flash error + error=business
        wDao.throwOnWrite = new WarehouseDAO.WarehouseBusinessException("Không cho phép âm kho.");
        Map<String, Object> sBiz = sessionWith(userWithRole(3, "WAREHOUSE"));
        ServletHarness hBiz = new ServletHarness(
                Map.of("action", "adjust_down", "productId", "5", "quantity", "999"), sBiz);
        new WarehouseServlet(wDao, cDao).doPost(hBiz.request, hBiz.response);
        assertEquals("/QLBHDT/staff/warehouse?error=business", hBiz.redirectedTo.get());
        assertEquals("Không cho phép âm kho.", sBiz.get(WarehouseServlet.SESSION_FLASH_ERROR_KEY));

        // PersistenceException ở doPost -> error=system_error, không 500
        wDao.throwOnWrite = new PersistenceException("Simulated DB fail");
        ServletHarness hDbPost = new ServletHarness(
                Map.of("action", "restock", "productId", "5", "quantity", "5"),
                sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new WarehouseServlet(wDao, cDao).doPost(hDbPost.request, hDbPost.response));
        assertEquals("/QLBHDT/staff/warehouse?error=system_error", hDbPost.redirectedTo.get());

        // PersistenceException ở doGet -> forward warehouse.jsp với error thân thiện, không 500
        wDao.throwOnRead = new PersistenceException("Simulated DB fail");
        ServletHarness hDbGet = new ServletHarness(Map.of(), sessionWith(userWithRole(1, "ADMIN")));
        assertDoesNotThrow(() -> new WarehouseServlet(wDao, cDao).doGet(hDbGet.request, hDbGet.response));
        assertEquals("/WEB-INF/views/staff/warehouse.jsp", hDbGet.forwardedTo.get());
        assertNotNull(hDbGet.reqAttrs.get("error"));
    }

    @Test
    void doPost_auditStock_rbacVaValidate() throws Exception {
        StubWarehouseDAO wDao = new StubWarehouseDAO();
        StubCategoryDAO cDao = new StubCategoryDAO();

        // SALES và CUSTOMER bị 403 khi gọi audit_stock
        for (String role : new String[]{"SALES", "CUSTOMER"}) {
            ServletHarness hDenied = new ServletHarness(
                    Map.of("action", "audit_stock", "productId", "5", "actualQuantity", "3", "note", "Test"),
                    sessionWith(userWithRole(2, role)));
            new WarehouseServlet(wDao, cDao).doPost(hDenied.request, hDenied.response);
            assertEquals(HttpServletResponse.SC_FORBIDDEN, hDenied.status.get());
            assertFalse(wDao.auditCalled);
        }

        // Số âm bị chặn
        ServletHarness hNeg = new ServletHarness(
                Map.of("action", "audit_stock", "productId", "5", "actualQuantity", "-2", "note", "Test"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doPost(hNeg.request, hNeg.response);
        assertEquals("/QLBHDT/staff/warehouse?error=invalid_input", hNeg.redirectedTo.get());
        assertFalse(wDao.auditCalled);

        // WAREHOUSE gọi audit_stock hợp lệ (actualQuantity = 0 vẫn hợp lệ)
        ServletHarness hOk = new ServletHarness(
                Map.of("action", "audit_stock", "productId", "5", "actualQuantity", "0", "note", "Kiểm kê hết hàng"),
                sessionWith(userWithRole(3, "WAREHOUSE")));
        new WarehouseServlet(wDao, cDao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/staff/warehouse?message=audited", hOk.redirectedTo.get());
        assertTrue(wDao.auditCalled);
        assertEquals(3, wDao.lastStaffId);
        assertEquals(0, wDao.lastActualQty);
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("currentUser", user);
        return attrs;
    }

    private static class StubWarehouseDAO extends WarehouseDAO {
        long totalCount = 1;
        String lastKeyword;
        String lastStockFilter;
        boolean findInventoryCalled;
        boolean restockCalled;
        boolean adjustDownCalled;
        boolean auditCalled;
        int lastStaffId;
        int lastQty;
        int lastActualQty;
        RuntimeException throwOnRead;
        RuntimeException throwOnWrite;

        @Override
        public Map<String, Long> getInventoryStats() {
            if (throwOnRead != null) throw throwOnRead;
            return Map.of("totalProducts", 12L, "outOfStockCount", 2L, "lowStockCount", 1L, "totalUnits", 200L);
        }

        @Override
        public long countInventoryFiltered(String keyword, Integer categoryId, String stockFilter) {
            if (throwOnRead != null) throw throwOnRead;
            lastKeyword = keyword;
            lastStockFilter = stockFilter;
            return totalCount;
        }

        @Override
        public List<Product> findInventoryFiltered(String keyword, Integer categoryId, String stockFilter, int page, int pageSize) {
            findInventoryCalled = true;
            return Collections.emptyList();
        }

        @Override
        public List<Supplier> findAllSuppliers() {
            return List.of(new Supplier(1, "NCC ABC", null, BigDecimal.ZERO));
        }

        @Override
        public List<StockReceipt> findRecentReceipts(int limit) {
            return Collections.emptyList();
        }

        @Override
        public List<ShipmentRecord> findRecentShipments(int limit) {
            return Collections.emptyList();
        }

        @Override
        public List<com.coretech.entity.StockAudit> findRecentAudits(int limit) {
            return Collections.emptyList();
        }

        @Override
        public int auditStock(int productId, int actualQuantity, int staffId, String note) {
            if (throwOnWrite != null) throw throwOnWrite;
            auditCalled = true;
            lastStaffId = staffId;
            lastActualQty = actualQuantity;
            return 1;
        }

        @Override
        public int restockProduct(int productId, int quantity, int warehouseStaffId, Integer supplierId, BigDecimal importPrice) {
            if (throwOnWrite != null) throw throwOnWrite;
            restockCalled = true;
            lastStaffId = warehouseStaffId;
            lastQty = quantity;
            return 10;
        }

        @Override
        public boolean adjustStockDown(int productId, int quantity) {
            if (throwOnWrite != null) throw throwOnWrite;
            adjustDownCalled = true;
            lastQty = quantity;
            return true;
        }
    }

    private static class StubCategoryDAO extends CategoryDAO {
        @Override
        public List<Category> findAll() {
            return Collections.emptyList();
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
