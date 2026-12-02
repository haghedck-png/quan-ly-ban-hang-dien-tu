package com.coretech.controller;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.util.PasswordUtil;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.RollbackException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho RegisterServlet (validate, trùng lặp, lỗi CSDL, tạo mới không tạo session)
class RegisterServletTest {

    @Test
    void doGet_chuaDangNhap_hienFormVaCoHeaderChongCache() throws Exception {
        RegisterHarness h = new RegisterHarness("/QLBHDT", null, Map.of());
        new RegisterServlet(new StubUserDAO()).doGet(h.request, h.response);

        assertEquals("no-cache, no-store, must-revalidate", h.headers.get("Cache-Control"));
        assertEquals("no-cache", h.headers.get("Pragma"));
        assertEquals(0L, h.dateHeaders.get("Expires"));
        assertEquals("/WEB-INF/views/auth/register.jsp", h.forwardedTo.get());
        assertNull(h.redirectedTo.get());
    }

    @Test
    void doGet_daDangNhap_dieuHuongTheoVaiTro() throws Exception {
        User admin = new User();
        admin.setRoleName("ADMIN");
        RegisterHarness hAdmin = new RegisterHarness("/QLBHDT", admin, Map.of());
        new RegisterServlet(new StubUserDAO()).doGet(hAdmin.request, hAdmin.response);
        assertEquals("/QLBHDT/admin/dashboard", hAdmin.redirectedTo.get());

        User sales = new User();
        sales.setRoleName("SALES");
        RegisterHarness hSales = new RegisterHarness("/QLBHDT", sales, Map.of());
        new RegisterServlet(new StubUserDAO()).doGet(hSales.request, hSales.response);
        assertEquals("/QLBHDT/staff/dashboard", hSales.redirectedTo.get());

        User customer = new User();
        customer.setRoleName("CUSTOMER");
        RegisterHarness hCust = new RegisterHarness("/QLBHDT", customer, Map.of());
        new RegisterServlet(new StubUserDAO()).doGet(hCust.request, hCust.response);
        assertEquals("/QLBHDT/home", hCust.redirectedTo.get());
    }

    @Test
    void doPost_validateThieuHoacSaiDinhDang_giuInputVaKhongTraMatKhau() throws Exception {
        Map<String, String> params = new HashMap<>(validParams());
        params.put("username", "ab");
        RegisterHarness h = new RegisterHarness("/QLBHDT", null, params);
        new RegisterServlet(new StubUserDAO()).doPost(h.request, h.response);

        assertEquals("/WEB-INF/views/auth/register.jsp", h.forwardedTo.get());
        assertEquals("Tên đăng nhập từ 3–50 ký tự, chỉ gồm chữ, số và dấu gạch dưới.", h.reqAttrs.get("error"));
        assertEquals("Nguyễn Văn A", h.reqAttrs.get("fullname"));
        assertEquals("ab", h.reqAttrs.get("username"));
        assertNull(h.reqAttrs.get("password"));
        assertNull(h.reqAttrs.get("confirm"));
    }

    @Test
    void doPost_validateCacTruongConLai() throws Exception {
        // Họ tên quá ngắn
        Map<String, String> p1 = new HashMap<>(validParams());
        p1.put("fullname", "A");
        RegisterHarness h1 = new RegisterHarness("/QLBHDT", null, p1);
        new RegisterServlet(new StubUserDAO()).doPost(h1.request, h1.response);
        assertEquals("Họ và tên phải từ 2 đến 100 ký tự.", h1.reqAttrs.get("error"));

        // Email sai định dạng
        Map<String, String> p2 = new HashMap<>(validParams());
        p2.put("email", "sai-email");
        RegisterHarness h2 = new RegisterHarness("/QLBHDT", null, p2);
        new RegisterServlet(new StubUserDAO()).doPost(h2.request, h2.response);
        assertEquals("Email không hợp lệ hoặc vượt quá 100 ký tự.", h2.reqAttrs.get("error"));

        // Số điện thoại sai định dạng
        Map<String, String> p3 = new HashMap<>(validParams());
        p3.put("phone", "12345");
        RegisterHarness h3 = new RegisterHarness("/QLBHDT", null, p3);
        new RegisterServlet(new StubUserDAO()).doPost(h3.request, h3.response);
        assertEquals("Số điện thoại không hợp lệ (ví dụ: 0901234567).", h3.reqAttrs.get("error"));

        // Mật khẩu ngắn
        Map<String, String> p4 = new HashMap<>(validParams());
        p4.put("password", "12345");
        p4.put("confirm", "12345");
        RegisterHarness h4 = new RegisterHarness("/QLBHDT", null, p4);
        new RegisterServlet(new StubUserDAO()).doPost(h4.request, h4.response);
        assertEquals("Mật khẩu phải từ 6 đến 50 ký tự.", h4.reqAttrs.get("error"));

        // Nhập lại mật khẩu không khớp
        Map<String, String> p5 = new HashMap<>(validParams());
        p5.put("confirm", "khac123");
        RegisterHarness h5 = new RegisterHarness("/QLBHDT", null, p5);
        new RegisterServlet(new StubUserDAO()).doPost(h5.request, h5.response);
        assertEquals("Mật khẩu nhập lại chưa khớp.", h5.reqAttrs.get("error"));

        // Chưa tick đồng ý điều khoản
        Map<String, String> p6 = new HashMap<>(validParams());
        p6.remove("agree");
        RegisterHarness h6 = new RegisterHarness("/QLBHDT", null, p6);
        new RegisterServlet(new StubUserDAO()).doPost(h6.request, h6.response);
        assertEquals("Bạn cần đồng ý với điều khoản để tiếp tục.", h6.reqAttrs.get("error"));
    }

    @Test
    void doPost_trungUsernameVaTrungEmail_traThongBaoChinhXac() throws Exception {
        StubUserDAO daoDupUser = new StubUserDAO();
        daoDupUser.usernameExists = true;
        RegisterHarness h1 = new RegisterHarness("/QLBHDT", null, validParams());
        new RegisterServlet(daoDupUser).doPost(h1.request, h1.response);
        assertEquals("Tên đăng nhập không khả dụng, vui lòng chọn tên khác.", h1.reqAttrs.get("error"));
        assertNull(daoDupUser.insertedUser);

        StubUserDAO daoDupEmail = new StubUserDAO();
        daoDupEmail.emailExists = true;
        Map<String, String> pEmail = new HashMap<>(validParams());
        pEmail.put("email", "admin@coretech.vn");
        RegisterHarness h2 = new RegisterHarness("/QLBHDT", null, pEmail);
        new RegisterServlet(daoDupEmail).doPost(h2.request, h2.response);
        assertEquals("Email này đã được sử dụng, vui lòng dùng email khác.", h2.reqAttrs.get("error"));
        assertNull(daoDupEmail.insertedUser);
    }

    @Test
    void doPost_loiCSDL_traThongBaoHeThongBan() throws Exception {
        StubUserDAO daoErr = new StubUserDAO();
        daoErr.throwOnCall = true;
        RegisterHarness h = new RegisterHarness("/QLBHDT", null, validParams());
        new RegisterServlet(daoErr).doPost(h.request, h.response);

        assertEquals("/WEB-INF/views/auth/register.jsp", h.forwardedTo.get());
        assertEquals("Hệ thống đang bận, vui lòng thử lại sau.", h.reqAttrs.get("error"));
    }

    @Test
    void doPost_hopLeBoTrongEmailPhone_chuyenHuongLoginVaKhongTaoSession() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        Map<String, String> params = new HashMap<>(validParams());
        params.put("email", "");
        params.put("phone", "   ");

        RegisterHarness h = new RegisterHarness("/QLBHDT_war_exploded", null, params);
        new RegisterServlet(dao).doPost(h.request, h.response);

        assertEquals("/QLBHDT_war_exploded/login?message=registered", h.redirectedTo.get());
        assertFalse(h.sessionCreated.get(), "Đăng ký thành công không được tự tạo session đăng nhập");
        assertNotNull(dao.insertedUser);
        assertEquals("nguyenvana", dao.insertedUser.getUsername());
        assertEquals("Nguyễn Văn A", dao.insertedUser.getFullname());
        assertNull(dao.insertedUser.getEmail());
        assertNull(dao.insertedUser.getPhone());
        assertTrue(dao.insertedUser.getPassword().startsWith("$2a$"));
        assertTrue(PasswordUtil.checkPassword("secret123", dao.insertedUser.getPassword()));
    }

    @Test
    void doPost_chuanHoaSoDienThoaiBoKhoangTrangTruocKhiLuu() throws Exception {
        StubUserDAO dao = new StubUserDAO();
        Map<String, String> params = new HashMap<>(validParams());
        params.put("phone", " 0901 234 567 ");

        RegisterHarness h = new RegisterHarness("/QLBHDT", null, params);
        new RegisterServlet(dao).doPost(h.request, h.response);

        assertEquals("/QLBHDT/login?message=registered", h.redirectedTo.get());
        assertNotNull(dao.insertedUser);
        assertEquals("0901234567", dao.insertedUser.getPhone());
    }

    @Test
    void doPost_daDangNhap_chuyenHuongTheoVaiTroVaKhongXuLyDangKy() throws Exception {
        User admin = new User();
        admin.setRoleName("ADMIN");
        StubUserDAO daoAdmin = new StubUserDAO();
        RegisterHarness hAdmin = new RegisterHarness("/QLBHDT", admin, validParams());
        new RegisterServlet(daoAdmin).doPost(hAdmin.request, hAdmin.response);
        assertEquals("/QLBHDT/admin/dashboard", hAdmin.redirectedTo.get());
        assertNull(daoAdmin.insertedUser);

        User sales = new User();
        sales.setRoleName("SALES");
        StubUserDAO daoSales = new StubUserDAO();
        RegisterHarness hSales = new RegisterHarness("/QLBHDT", sales, validParams());
        new RegisterServlet(daoSales).doPost(hSales.request, hSales.response);
        assertEquals("/QLBHDT/staff/dashboard", hSales.redirectedTo.get());
        assertNull(daoSales.insertedUser);

        User customer = new User();
        customer.setRoleName("CUSTOMER");
        StubUserDAO daoCust = new StubUserDAO();
        RegisterHarness hCust = new RegisterHarness("/QLBHDT", customer, validParams());
        new RegisterServlet(daoCust).doPost(hCust.request, hCust.response);
        assertEquals("/QLBHDT/home", hCust.redirectedTo.get());
        assertNull(daoCust.insertedUser);
    }

    @Test
    void doPost_raceConditionMaLoi2627Va2601_traThongBaoTrungThanThien() throws Exception {
        // Trường hợp 1: trùng chỉ mục UX_Users_Email (mã lỗi 2601 bọc trong RollbackException -> PersistenceException)
        StubUserDAO dao2601 = new StubUserDAO();
        SQLException sql2601 = new SQLException(
                "Cannot insert duplicate key row in object 'dbo.Users' with unique index 'UX_Users_Email'.",
                "23000", 2601);
        dao2601.insertException = new RollbackException("Transaction commit failed",
                new PersistenceException("Constraint violation", sql2601));
        RegisterHarness h1 = new RegisterHarness("/QLBHDT", null, validParams());
        new RegisterServlet(dao2601).doPost(h1.request, h1.response);

        assertEquals("/WEB-INF/views/auth/register.jsp", h1.forwardedTo.get());
        assertEquals("Email này đã được sử dụng, vui lòng dùng email khác.", h1.reqAttrs.get("error"));
        assertEquals("Nguyễn Văn A", h1.reqAttrs.get("fullname"));
        assertEquals("nguyenvana", h1.reqAttrs.get("username"));
        assertEquals("nguyenvana@example.com", h1.reqAttrs.get("email"));
        assertEquals("0901234567", h1.reqAttrs.get("phone"));
        assertNull(h1.reqAttrs.get("password"));
        assertNull(h1.reqAttrs.get("confirm"));

        // Trường hợp 2: trùng ràng buộc UNIQUE (mã lỗi 2627 bọc trong PersistenceException)
        StubUserDAO dao2627 = new StubUserDAO();
        SQLException sql2627 = new SQLException(
                "Violation of UNIQUE KEY constraint 'UQ__Users__username'.",
                "23000", 2627);
        dao2627.insertException = new PersistenceException("Constraint violation", sql2627);
        RegisterHarness h2 = new RegisterHarness("/QLBHDT", null, validParams());
        new RegisterServlet(dao2627).doPost(h2.request, h2.response);

        assertEquals("/WEB-INF/views/auth/register.jsp", h2.forwardedTo.get());
        assertEquals("Tên đăng nhập hoặc email đã được sử dụng, vui lòng kiểm tra lại.", h2.reqAttrs.get("error"));
        assertEquals("nguyenvana", h2.reqAttrs.get("username"));
        assertNull(h2.reqAttrs.get("password"));
        assertNull(h2.reqAttrs.get("confirm"));
    }

    private Map<String, String> validParams() {
        Map<String, String> m = new HashMap<>();
        m.put("fullname", "Nguyễn Văn A");
        m.put("username", "nguyenvana");
        m.put("email", "nguyenvana@example.com");
        m.put("phone", "0901234567");
        m.put("password", "secret123");
        m.put("confirm", "secret123");
        m.put("agree", "on");
        return m;
    }

    private static class StubUserDAO extends UserDAO {
        boolean usernameExists = false;
        boolean emailExists = false;
        boolean insertResult = true;
        boolean throwOnCall = false;
        RuntimeException insertException = null;
        User insertedUser = null;

        @Override
        public boolean existsByUsername(String username) {
            if (throwOnCall) throw new PersistenceException("Simulated DB failure");
            return usernameExists;
        }

        @Override
        public boolean existsByEmail(String email) {
            if (throwOnCall) throw new PersistenceException("Simulated DB failure");
            return emailExists;
        }

        @Override
        public boolean insertCustomer(User user) {
            if (throwOnCall) throw new PersistenceException("Simulated DB failure");
            if (insertException != null) throw insertException;
            this.insertedUser = user;
            return insertResult;
        }
    }

    private static class RegisterHarness {
        final Map<String, Object> reqAttrs = new HashMap<>();
        final Map<String, String> headers = new HashMap<>();
        final Map<String, Long> dateHeaders = new HashMap<>();
        final AtomicReference<String> forwardedTo = new AtomicReference<>();
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final AtomicBoolean sessionCreated = new AtomicBoolean(false);

        final HttpServletRequest request;
        final HttpServletResponse response;

        RegisterHarness(String contextPath, User currentUser, Map<String, String> params) {
            Map<String, Object> sessionAttrs = new HashMap<>();
            if (currentUser != null) {
                sessionAttrs.put("currentUser", currentUser);
            }

            HttpSession sessionProxy = (HttpSession) Proxy.newProxyInstance(
                    RegisterHarness.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getAttribute" -> sessionAttrs.get((String) args[0]);
                        case "setAttribute" -> {
                            sessionAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        default -> null;
                    }
            );

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    RegisterHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getContextPath" -> contextPath;
                        case "getParameter" -> params.get((String) args[0]);
                        case "setAttribute" -> {
                            reqAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "getAttribute" -> reqAttrs.get((String) args[0]);
                        case "getSession" -> {
                            boolean create = args == null || args.length == 0 || Boolean.TRUE.equals(args[0]);
                            if (currentUser != null) {
                                yield sessionProxy;
                            }
                            if (create) {
                                sessionCreated.set(true);
                                yield sessionProxy;
                            }
                            yield null;
                        }
                        case "getRequestDispatcher" -> {
                            String target = (String) args[0];
                            yield (RequestDispatcher) Proxy.newProxyInstance(
                                    RegisterHarness.class.getClassLoader(),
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
                    RegisterHarness.class.getClassLoader(),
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
                        case "sendRedirect" -> {
                            redirectedTo.set((String) args[0]);
                            yield null;
                        }
                        default -> null;
                    }
            );
        }
    }
}
