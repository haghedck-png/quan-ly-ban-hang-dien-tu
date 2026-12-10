package com.coretech.controller;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

// Xử lý hiển thị form và đăng ký tài khoản khách hàng mới (/register)
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    private static final String REGISTER_VIEW = "/WEB-INF/views/auth/register.jsp";
    private static final Logger LOGGER = Logger.getLogger(RegisterServlet.class.getName());
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(0|\\+84)\\d{9}$");

    private final UserDAO userDAO;

    public RegisterServlet() {
        this(new UserDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị
    RegisterServlet(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            User currentUser = (User) session.getAttribute("currentUser");
            redirectByRole(currentUser.getRoleName(), request, response);
            return;
        }
        request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        setNoCacheHeaders(response);

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            User currentUser = (User) session.getAttribute("currentUser");
            redirectByRole(currentUser.getRoleName(), request, response);
            return;
        }

        String fullname = trimParam(request.getParameter("fullname"));
        String username = trimParam(request.getParameter("username"));
        String email = trimParam(request.getParameter("email"));
        String phone = trimParam(request.getParameter("phone"));
        String password = request.getParameter("password");
        String confirm = request.getParameter("confirm");
        String agree = request.getParameter("agree");

        // 1. Validate họ và tên (2–100 ký tự)
        if (fullname.length() < 2 || fullname.length() > 100) {
            forwardError(request, response, fullname, username, email, phone,
                    "Họ và tên phải từ 2 đến 100 ký tự.");
            return;
        }

        // 2. Validate tên đăng nhập (3–50 ký tự, chữ/số/gạch dưới)
        if (username.length() < 3 || username.length() > 50 || !USERNAME_PATTERN.matcher(username).matches()) {
            forwardError(request, response, fullname, username, email, phone,
                    "Tên đăng nhập từ 3–50 ký tự, chỉ gồm chữ, số và dấu gạch dưới.");
            return;
        }

        // 3. Validate email (tùy chọn; nếu nhập thì <= 100 ký tự và đúng định dạng)
        if (!email.isEmpty() && (email.length() > 100 || !EMAIL_PATTERN.matcher(email).matches())) {
            forwardError(request, response, fullname, username, email, phone,
                    "Email không hợp lệ hoặc vượt quá 100 ký tự.");
            return;
        }

        // 4. Validate số điện thoại (tùy chọn; nếu nhập thì bỏ khoảng trắng và khớp ^(0|\+84)\d{9}$)
        String normalizedPhone = "";
        if (!phone.isEmpty()) {
            normalizedPhone = phone.replaceAll("\\s+", "");
            if (!PHONE_PATTERN.matcher(normalizedPhone).matches()) {
                forwardError(request, response, fullname, username, email, phone,
                        "Số điện thoại không hợp lệ (ví dụ: 0901234567).");
                return;
            }
        }

        // 5. Validate mật khẩu (6–50 ký tự, không trim)
        if (password == null || password.length() < 6 || password.length() > 50) {
            forwardError(request, response, fullname, username, email, phone,
                    "Mật khẩu phải từ 6 đến 50 ký tự.");
            return;
        }

        // 6. Validate mật khẩu nhập lại
        if (confirm == null || !confirm.equals(password)) {
            forwardError(request, response, fullname, username, email, phone,
                    "Mật khẩu nhập lại chưa khớp.");
            return;
        }

        // 7. Validate đồng ý điều khoản
        if (agree == null || agree.isBlank()) {
            forwardError(request, response, fullname, username, email, phone,
                    "Bạn cần đồng ý với điều khoản để tiếp tục.");
            return;
        }

        // Kiểm tra trùng lặp và lưu tài khoản CUSTOMER vào CSDL
        try {
            if (userDAO.existsByUsername(username)) {
                forwardError(request, response, fullname, username, email, phone,
                        "Tên đăng nhập không khả dụng, vui lòng chọn tên khác.");
                return;
            }

            if (!email.isEmpty() && userDAO.existsByEmail(email)) {
                forwardError(request, response, fullname, username, email, phone,
                        "Email này đã được sử dụng, vui lòng dùng email khác.");
                return;
            }

            User newCustomer = new User();
            newCustomer.setFullname(fullname);
            newCustomer.setUsername(username);
            newCustomer.setPassword(PasswordUtil.hashPassword(password));
            newCustomer.setEmail(email.isEmpty() ? null : email);
            newCustomer.setPhone(normalizedPhone.isEmpty() ? null : normalizedPhone);

            if (!userDAO.insertCustomer(newCustomer)) {
                forwardError(request, response, fullname, username, email, phone,
                        "Hệ thống đang bận, vui lòng thử lại sau.");
                return;
            }

            // Đăng ký thành công -> chuyển hướng về trang đăng nhập (không tự tạo session)
            response.sendRedirect(request.getContextPath() + "/login?message=registered");
        } catch (RuntimeException e) {
            SQLException duplicateCause = findSqlDuplicateCause(e);
            if (duplicateCause != null) {
                // Xử lý race condition trùng ràng buộc/chỉ mục duy nhất của SQL Server (2627 / 2601)
                String duplicateMessage = resolveDuplicateMessage(username, email, duplicateCause.getMessage());
                forwardError(request, response, fullname, username, email, phone, duplicateMessage);
                return;
            }
            LOGGER.log(Level.SEVERE, "Loi CSDL tai RegisterServlet", e);
            forwardError(request, response, fullname, username, email, phone,
                    "Hệ thống đang bận, vui lòng thử lại sau.");
        }
    }

    // Duyệt chuỗi cause để tìm lỗi trùng khóa SQL Server (2627 / 2601) bọc trong PersistenceException
    private SQLException findSqlDuplicateCause(Throwable throwable) {
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth < 15) {
            if (current instanceof SQLException sqlEx) {
                int code = sqlEx.getErrorCode();
                if (code == 2627 || code == 2601) {
                    return sqlEx;
                }
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
            depth++;
        }
        return null;
    }

    private String resolveDuplicateMessage(String username, String email, String sqlMessage) {
        if (sqlMessage != null && sqlMessage.toLowerCase().contains("ux_users_email")) {
            return "Email này đã được sử dụng, vui lòng dùng email khác.";
        }
        try {
            if (userDAO.existsByUsername(username)) {
                return "Tên đăng nhập không khả dụng, vui lòng chọn tên khác.";
            }
            if (!email.isEmpty() && userDAO.existsByEmail(email)) {
                return "Email này đã được sử dụng, vui lòng dùng email khác.";
            }
        } catch (RuntimeException ignored) {
            // Bỏ qua nếu kiểm tra lại thất bại, trả về thông báo trùng chung thân thiện
        }
        return "Tên đăng nhập hoặc email đã được sử dụng, vui lòng kiểm tra lại.";
    }

    private String trimParam(String value) {
        return (value == null) ? "" : value.trim();
    }

    private void setNoCacheHeaders(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
    }

    private void forwardError(HttpServletRequest request, HttpServletResponse response,
                              String fullname, String username, String email, String phone,
                              String errorMessage) throws ServletException, IOException {
        request.setAttribute("error", errorMessage);
        request.setAttribute("fullname", fullname);
        request.setAttribute("username", username);
        request.setAttribute("email", email);
        request.setAttribute("phone", phone);
        request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
    }

    private void redirectByRole(String roleName, HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String ctx = request.getContextPath();
        if ("ADMIN".equals(roleName)) {
            response.sendRedirect(ctx + "/admin/dashboard");
        } else if ("SALES".equals(roleName) || "WAREHOUSE".equals(roleName) || "TECHNICAL".equals(roleName)) {
            response.sendRedirect(ctx + "/staff/dashboard");
        } else {
            response.sendRedirect(ctx + "/home");
        }
    }
}
