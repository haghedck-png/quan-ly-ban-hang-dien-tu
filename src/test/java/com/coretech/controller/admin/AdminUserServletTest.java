package com.coretech.controller.admin;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.util.PasswordUtil;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho AdminUserServlet (lọc, phân trang, CRUD, đổi/giữ mật khẩu, chống tự khóa Admin, chặn FK & lỗi SQL)
class AdminUserServletTest {

    private User adminUser() {
        return new User(1, 1, "admin", null, "Quản trị viên", "admin@coretech.vn", "0900000001", true, "ADMIN");
    }

    @Test
    void doGet_locCatKeyword100KyTuVaTotalItems0BoQuaFindFilteredVaEditKhongLoPassword() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        User sales = new User(2, 2, "sales01", "$2a$12$secret", "Nguyễn Minh Sales", "sales01@coretech.vn", "0900000002", true, "SALES");
        dao.byId.put(2, sales);
        dao.totalCount = 0;

        String longKw = "a".repeat(150);
        ServletHarness h = new ServletHarness(
                Map.of("action", "edit", "id", "2", "keyword", longKw, "role", "SALES", "status", "active", "page", "3"),
                sessionWith(adminUser()));
        new AdminUserServlet(dao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/admin/users.jsp", h.forwardedTo.get());
        assertEquals(100, dao.lastCountKeyword.length(), "Keyword phải được cắt gọn về đúng 100 ký tự");
        assertFalse(dao.findFilteredCalled, "Khi totalItems == 0 phải bỏ qua gọi findFiltered");
        assertEquals(1, h.reqAttrs.get("currentPage"));
        assertEquals(0, h.reqAttrs.get("totalPages"));
        assertEquals("edit", h.reqAttrs.get("formMode"));
        assertEquals("sales01", h.reqAttrs.get("formUsername"));
        assertNull(h.reqAttrs.get("formPassword"), "Không được truyền password hash ra form sửa");
    }

    @Test
    void doPost_createHopLeBamBCryptVaValidateTrungLap() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        dao.existingUsernames.add("admin");
        dao.existingEmails.add("admin@coretech.vn");

        // 1. Tạo hợp lệ -> mật khẩu được băm BCrypt và PRG redirect
        ServletHarness hOk = new ServletHarness(Map.of(
                "action", "create",
                "username", "sales_new",
                "fullname", "Lê Bán Hàng",
                "email", "sales_new@coretech.vn",
                "phone", "0901234567",
                "role", "SALES",
                "password", "secret123",
                "is_active", "true"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hOk.request, hOk.response);

        assertEquals("/QLBHDT/admin/users?message=created", hOk.redirectedTo.get());
        assertNotNull(dao.lastInserted);
        assertEquals("SALES", dao.lastInserted.getRoleName());
        assertTrue(dao.lastInserted.getPassword().startsWith("$2a$"));
        assertTrue(PasswordUtil.checkPassword("secret123", dao.lastInserted.getPassword()));

        // 2. Trùng username -> chặn
        ServletHarness hDupUser = new ServletHarness(Map.of(
                "action", "create",
                "username", "admin",
                "fullname", "Tên Bất Kỳ",
                "role", "SALES",
                "password", "123456"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hDupUser.request, hDupUser.response);
        assertNull(hDupUser.redirectedTo.get());
        assertTrue(hDupUser.reqAttrs.get("error").toString().contains("Tên đăng nhập đã tồn tại"));

        // 3. Trùng email -> chặn
        ServletHarness hDupEmail = new ServletHarness(Map.of(
                "action", "create",
                "username", "valid_user2",
                "fullname", "Tên Hợp Lệ",
                "email", "admin@coretech.vn",
                "role", "CUSTOMER",
                "password", "123456"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hDupEmail.request, hDupEmail.response);
        assertNull(hDupEmail.redirectedTo.get());
        assertTrue(hDupEmail.reqAttrs.get("error").toString().contains("Email này đã được sử dụng"));

        // 4. Vai trò ngoài whitelist (ACCOUNTANT đã bị loại bỏ) -> chặn
        ServletHarness hBadRole = new ServletHarness(Map.of(
                "action", "create",
                "username", "acc01",
                "fullname", "Kế Toán",
                "role", "ACCOUNTANT",
                "password", "123456"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hBadRole.request, hBadRole.response);
        assertNull(hBadRole.redirectedTo.get());
        assertTrue(hBadRole.reqAttrs.get("error").toString().contains("Vai trò"));
    }

    @Test
    void doPost_updateGiuNguyenMatKhauKhiDeTrongVaDoiMatKhauKhiCoNhap() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        dao.byId.put(2, new User(2, 2, "sales01", null, "Sales Cũ", "sales01@coretech.vn", "0900000002", true, "SALES"));

        // Để trống mật khẩu -> password truyền xuống DAO là null (giữ nguyên hash cũ)
        ServletHarness hKeep = new ServletHarness(Map.of(
                "action", "update",
                "user_id", "2",
                "fullname", "Sales Mới",
                "email", "sales01@coretech.vn",
                "phone", "0900000002",
                "role", "WAREHOUSE",
                "password", "",
                "is_active", "true"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hKeep.request, hKeep.response);
        assertEquals("/QLBHDT/admin/users?message=updated", hKeep.redirectedTo.get());
        assertNull(dao.lastUpdated.getPassword(), "Để trống mật khẩu phải giữ null để DAO không ghi đè hash cũ");
        assertEquals("WAREHOUSE", dao.lastUpdated.getRoleName());

        // Có nhập mật khẩu mới -> băm BCrypt mới
        ServletHarness hChange = new ServletHarness(Map.of(
                "action", "update",
                "user_id", "2",
                "fullname", "Sales Mới",
                "role", "SALES",
                "password", "newpass2026",
                "is_active", "true"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hChange.request, hChange.response);
        assertEquals("/QLBHDT/admin/users?message=updated", hChange.redirectedTo.get());
        assertNotNull(dao.lastUpdated.getPassword());
        assertTrue(PasswordUtil.checkPassword("newpass2026", dao.lastUpdated.getPassword()));
    }

    @Test
    void doPost_baoVeChongTuXoaTuKhoaVaTuHaQuyenAdminDangDangNhap() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        dao.byId.put(1, adminUser());

        // 1. Tự xóa chính mình -> bị chặn
        ServletHarness hSelfDel = new ServletHarness(Map.of("action", "delete", "user_id", "1"), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hSelfDel.request, hSelfDel.response);
        assertNull(hSelfDel.redirectedTo.get());
        assertTrue(hSelfDel.reqAttrs.get("error").toString().contains("Không thể tự xóa"));
        assertFalse(dao.deleteCalled);

        // 2. Tự khóa chính mình qua toggle -> bị chặn
        ServletHarness hSelfToggle = new ServletHarness(Map.of("action", "toggle", "user_id", "1"), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hSelfToggle.request, hSelfToggle.response);
        assertNull(hSelfToggle.redirectedTo.get());
        assertTrue(hSelfToggle.reqAttrs.get("error").toString().contains("Không thể tự khóa"));
        assertFalse(dao.toggleCalled);

        // 3. Tự hạ vai trò ADMIN -> bị chặn
        ServletHarness hSelfDemote = new ServletHarness(Map.of(
                "action", "update",
                "user_id", "1",
                "fullname", "Quản trị viên",
                "role", "SALES",
                "is_active", "true"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hSelfDemote.request, hSelfDemote.response);
        assertNull(hSelfDemote.redirectedTo.get());
        assertTrue(hSelfDemote.reqAttrs.get("error").toString().contains("Không thể tự hạ vai trò ADMIN"));

        // 4. Tự tắt is_active trong form update -> bị chặn
        ServletHarness hSelfDeactivate = new ServletHarness(Map.of(
                "action", "update",
                "user_id", "1",
                "fullname", "Quản trị viên",
                "role", "ADMIN"
        ), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hSelfDeactivate.request, hSelfDeactivate.response);
        assertNull(hSelfDeactivate.redirectedTo.get());
        assertTrue(hSelfDeactivate.reqAttrs.get("error").toString().contains("Không thể tự khóa"));
    }

    @Test
    void doPost_deleteChanDinhKhoaNgoaiVaXoaSachVaToggleThanhCong() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        dao.byId.put(5, new User(5, 5, "khach01", null, "Nguyễn Văn An", "an@gmail.com", "0911000001", true, "CUSTOMER"));
        dao.byId.put(9, new User(9, 5, "temp_clean", null, "Khách Tạm", null, null, true, "CUSTOMER"));
        dao.orderRefs.put(5, 3);
        dao.reviewRefs.put(5, 2);

        // Xóa khach01 dính FK -> bị chặn kèm số liệu & gợi ý Khóa
        ServletHarness hFk = new ServletHarness(Map.of("action", "delete", "user_id", "5"), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hFk.request, hFk.response);
        assertNull(hFk.redirectedTo.get());
        String err = hFk.reqAttrs.get("error").toString();
        assertTrue(err.contains("3 đơn hàng") && err.contains("2 đánh giá") && err.contains("Khóa"));
        assertFalse(dao.deleteCalled);

        // Toggle khóa khach01 -> thành công
        ServletHarness hToggle = new ServletHarness(Map.of("action", "toggle", "user_id", "5"), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hToggle.request, hToggle.response);
        assertEquals("/QLBHDT/admin/users?message=toggled", hToggle.redirectedTo.get());
        assertTrue(dao.toggleCalled);

        // Xóa user sạch (ID 9) -> thành công
        ServletHarness hCleanDel = new ServletHarness(Map.of("action", "delete", "user_id", "9"), sessionWith(adminUser()));
        new AdminUserServlet(dao).doPost(hCleanDel.request, hCleanDel.response);
        assertEquals("/QLBHDT/admin/users?message=deleted", hCleanDel.redirectedTo.get());
        assertTrue(dao.deleteCalled);
    }

    @Test
    void doPost_loiJPAVaSql547VaSql2627_khongVang500() throws Exception {
        // 1. SQL 547 khi xóa -> thông báo khóa ngoại thân thiện
        StubUserDAO dao547 = new StubUserDAO();
        dao547.byId.put(8, new User(8, 5, "u8", null, "User 8", null, null, true, "CUSTOMER"));
        dao547.throwOnDelete = new PersistenceException("FK fail", new SQLException("FK constraint", "23000", 547));

        ServletHarness h547 = new ServletHarness(Map.of("action", "delete", "user_id", "8"), sessionWith(adminUser()));
        assertDoesNotThrow(() -> new AdminUserServlet(dao547).doPost(h547.request, h547.response));
        assertTrue(h547.reqAttrs.get("error").toString().contains("Khóa"));

        // 2. SQL 2601 (trùng UX_Users_Email) khi tạo -> báo trùng email
        StubUserDAO dao2601 = new StubUserDAO();
        dao2601.throwOnInsert = new PersistenceException("Unique fail",
                new SQLException("Cannot insert duplicate key row in object 'dbo.Users' with unique index 'UX_Users_Email'", "23000", 2601));

        ServletHarness h2601 = new ServletHarness(Map.of(
                "action", "create",
                "username", "race_user",
                "fullname", "Race Condition",
                "email", "race@coretech.vn",
                "role", "CUSTOMER",
                "password", "123456"
        ), sessionWith(adminUser()));
        assertDoesNotThrow(() -> new AdminUserServlet(dao2601).doPost(h2601.request, h2601.response));
        assertTrue(h2601.reqAttrs.get("error").toString().contains("Email"));
    }

    private Map<String, Object> sessionWith(User user) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("currentUser", user);
        return attrs;
    }

    private static class StubUserDAO extends UserDAO {
        final Map<Integer, User> byId = new HashMap<>();
        final java.util.Set<String> existingUsernames = new java.util.HashSet<>();
        final java.util.Set<String> existingEmails = new java.util.HashSet<>();
        final Map<Integer, Integer> orderRefs = new HashMap<>();
        final Map<Integer, Integer> reviewRefs = new HashMap<>();
        final Map<Integer, Integer> warrantyRefs = new HashMap<>();
        final Map<Integer, Integer> receiptRefs = new HashMap<>();
        long totalCount = 1;
        String lastCountKeyword;
        boolean findFilteredCalled;
        User lastInserted;
        User lastUpdated;
        boolean toggleCalled;
        boolean deleteCalled;
        RuntimeException throwOnInsert;
        RuntimeException throwOnDelete;

        @Override
        public long countFiltered(String keyword, String roleName, Boolean isActive) {
            lastCountKeyword = keyword;
            return totalCount;
        }

        @Override
        public List<User> findFiltered(String keyword, String roleName, Boolean isActive, int page, int pageSize) {
            findFilteredCalled = true;
            return List.copyOf(byId.values());
        }

        @Override
        public User findById(int userId) {
            return byId.get(userId);
        }

        @Override
        public boolean existsByUsername(String username, Integer excludeUserId) {
            return existingUsernames.contains(username.toLowerCase());
        }

        @Override
        public boolean existsByEmail(String email, Integer excludeUserId) {
            return existingEmails.contains(email.toLowerCase());
        }

        @Override
        public int insertByAdmin(User user) {
            if (throwOnInsert != null) {
                throw throwOnInsert;
            }
            lastInserted = user;
            return 99;
        }

        @Override
        public boolean updateByAdmin(User user) {
            lastUpdated = user;
            return true;
        }

        @Override
        public boolean toggleActive(int userId, boolean active) {
            toggleCalled = true;
            return true;
        }

        @Override
        public boolean delete(int userId) {
            if (throwOnDelete != null) {
                throw throwOnDelete;
            }
            deleteCalled = true;
            return true;
        }

        @Override
        public int countOrders(int userId) {
            return orderRefs.getOrDefault(userId, 0);
        }

        @Override
        public int countReviews(int userId) {
            return reviewRefs.getOrDefault(userId, 0);
        }

        @Override
        public int countWarrantyRequests(int userId) {
            return warrantyRefs.getOrDefault(userId, 0);
        }

        @Override
        public int countStockReceipts(int userId) {
            return receiptRefs.getOrDefault(userId, 0);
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
