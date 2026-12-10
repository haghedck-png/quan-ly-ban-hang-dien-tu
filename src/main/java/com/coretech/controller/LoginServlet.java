package com.coretech.controller;

import com.coretech.dao.UserDAO;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
import com.coretech.filter.CsrfFilter;
import com.coretech.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

// Xử lý hiển thị form và xác thực đăng nhập cho toàn bộ vai trò
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final String LOGIN_VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("currentUser") != null) {
            User currentUser = (User) session.getAttribute("currentUser");
            redirectByRole(currentUser.getRoleName(), request, response);
            return;
        }
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String username = request.getParameter("username");
        String password = request.getParameter("password");

        if (username != null) {
            username = username.trim();
        }

        // Validate dữ liệu phía server
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            forwardError(request, response, username, "Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
            return;
        }

        if (username.length() < 3 || username.length() > 50 || !username.matches("^[a-zA-Z0-9_]+$")) {
            forwardError(request, response, username, "Tên đăng nhập từ 3-50 ký tự, chỉ gồm chữ, số và dấu gạch dưới.");
            return;
        }

        if (password.length() < 6) {
            forwardError(request, response, username, "Mật khẩu phải có ít nhất 6 ký tự.");
            return;
        }

        User user;
        try {
            user = userDAO.findByUsername(username);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai LoginServlet", e);
            forwardError(request, response, username, "Hệ thống đang bận, vui lòng thử lại sau.");
            return;
        }
        if (user == null || !PasswordUtil.checkPassword(password, user.getPassword())) {
            forwardError(request, response, username, "Tên đăng nhập hoặc mật khẩu không chính xác.");
            return;
        }

        if (!user.isIsActive()) {
            forwardError(request, response, username, "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên.");
            return;
        }

        // 1. Lấy/tạo session TRƯỚC để tránh IllegalStateException khi gọi changeSessionId (đồng thời bảo toàn giỏ hàng)
        HttpSession session = request.getSession(true);

        // 2. Chống Session Fixation và xoay vòng CSRF token mới cho phiên đã xác thực
        request.changeSessionId();
        CsrfFilter.rotateToken(session);

        // 3. Xóa mã băm mật khẩu trước khi lưu user vào session
        user.setPassword(null);

        // 4. Lưu người dùng vào session (timeout 30 phút)
        session.setAttribute("currentUser", user);
        session.setMaxInactiveInterval(1800);

        // 5. Chuyển hướng an toàn về đường dẫn nội bộ trước đó hoặc theo vai trò
        String redirect = (String) session.getAttribute("redirectAfterLogin");
        session.removeAttribute("redirectAfterLogin");

        if (isValidInternalUrl(redirect)) {
            response.sendRedirect(request.getContextPath() + redirect);
        } else {
            redirectByRole(user.getRoleName(), request, response);
        }
    }

    private void forwardError(HttpServletRequest request, HttpServletResponse response,
                              String username, String errorMessage)
            throws ServletException, IOException {
        request.setAttribute("error", errorMessage);
        request.setAttribute("username", username);
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
    }

    private boolean isValidInternalUrl(String url) {
        return AuthFilter.isValidInternalPath(url);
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
