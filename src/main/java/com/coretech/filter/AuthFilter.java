package com.coretech.filter;

import com.coretech.entity.User;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Set;

// Bộ lọc xác thực, phân quyền theo role_name và chống cache cho các đường dẫn được bảo vệ
@WebFilter(
        filterName = "AuthFilter",
        urlPatterns = {
                "/admin", "/admin/*",
                "/staff", "/staff/*",
                "/checkout", "/checkout/*",
                "/profile", "/profile/*",
                "/orders", "/orders/*",
                "/reviews", "/reviews/*",
                "/warranty-requests", "/warranty-requests/*",
                "/consultations", "/consultations/*"
        }
)
public class AuthFilter implements Filter {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_SALES = "SALES";
    public static final String ROLE_WAREHOUSE = "WAREHOUSE";
    public static final String ROLE_TECHNICAL = "TECHNICAL";
    public static final String ROLE_CUSTOMER = "CUSTOMER";

    private static final Set<String> SALES_ALLOWED_ROLES = Set.of(
            ROLE_ADMIN, ROLE_SALES
    );

    private static final Set<String> WAREHOUSE_ALLOWED_ROLES = Set.of(
            ROLE_ADMIN, ROLE_WAREHOUSE
    );

    private static final Set<String> TECHNICAL_ALLOWED_ROLES = Set.of(
            ROLE_ADMIN, ROLE_TECHNICAL
    );

    private static final Set<String> STAFF_ALLOWED_ROLES = Set.of(
            ROLE_ADMIN, ROLE_SALES, ROLE_WAREHOUSE, ROLE_TECHNICAL
    );

    private static final Set<String> AUTHENTICATED_ROLES = Set.of(
            ROLE_ADMIN, ROLE_SALES, ROLE_WAREHOUSE, ROLE_TECHNICAL, ROLE_CUSTOMER
    );

    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Gán header chống cache để nút Back sau khi đăng xuất không xem lại được trang nội bộ
        httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        httpResponse.setHeader("Pragma", "no-cache");
        httpResponse.setDateHeader("Expires", 0);

        String servletPath = httpRequest.getServletPath();
        String pathInfo = httpRequest.getPathInfo();
        String path = buildInternalRequestPath(servletPath, pathInfo);

        HttpSession session = httpRequest.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        // Chưa đăng nhập -> lưu đường dẫn nội bộ và chuyển hướng về /login?error=login_required
        if (currentUser == null) {
            String targetAfterLogin = buildRedirectTarget(path, httpRequest.getQueryString());
            if (isValidInternalPath(targetAfterLogin)) {
                HttpSession newSession = (session != null) ? session : httpRequest.getSession(true);
                newSession.setAttribute("redirectAfterLogin", targetAfterLogin);
            }
            httpResponse.sendRedirect(httpRequest.getContextPath() + "/login?error=login_required");
            return;
        }

        // Đã đăng nhập nhưng không đủ quyền -> trả HTTP 403 và forward tới 403.jsp
        if (!hasAccess(path, currentUser.getRoleName())) {
            httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
            httpRequest.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
            return;
        }

        chain.doFilter(request, response);
    }

    // Ghép servletPath và pathInfo (khi servlet dùng wildcard /*) thành đường dẫn nội bộ
    public static String buildInternalRequestPath(String servletPath, String pathInfo) {
        String base = (servletPath != null) ? servletPath : "";
        if (pathInfo != null && !pathInfo.isEmpty()) {
            return base + pathInfo;
        }
        return base;
    }

    // Ghép thêm query string nếu hợp lệ để quay lại đúng trang sau khi đăng nhập
    public static String buildRedirectTarget(String path, String queryString) {
        if (path == null) {
            return null;
        }
        if (queryString != null && !queryString.isEmpty()) {
            return path + "?" + queryString;
        }
        return path;
    }

    // Kiểm tra đường dẫn thuộc khu vực quản trị (/admin hoặc /admin/*)
    public static boolean isAdminPath(String path) {
        return "/admin".equals(path) || (path != null && path.startsWith("/admin/"));
    }

    public static boolean isSalesPath(String path) {
        return "/staff/sales".equals(path) || (path != null && path.startsWith("/staff/sales/"))
                || "/staff/returns".equals(path) || (path != null && path.startsWith("/staff/returns/"))
                || "/staff/consultations".equals(path) || (path != null && path.startsWith("/staff/consultations/"));
    }

    public static boolean isWarehousePath(String path) {
        return "/staff/warehouse".equals(path) || (path != null && path.startsWith("/staff/warehouse/"));
    }

    public static boolean isTechnicalPath(String path) {
        return "/staff/technical".equals(path) || (path != null && path.startsWith("/staff/technical/"));
    }

    public static boolean isStaffPath(String path) {
        return "/staff".equals(path) || (path != null && path.startsWith("/staff/"));
    }

    public static boolean isAuthenticatedUserPath(String path) {
        if (path == null) {
            return false;
        }
        return "/checkout".equals(path) || path.startsWith("/checkout/")
                || "/profile".equals(path) || path.startsWith("/profile/")
                || "/orders".equals(path) || path.startsWith("/orders/")
                || "/reviews".equals(path) || path.startsWith("/reviews/")
                || "/warranty-requests".equals(path) || path.startsWith("/warranty-requests/")
                || "/consultations".equals(path) || path.startsWith("/consultations/");
    }

    // Kiểm tra đường dẫn có nằm trong danh sách cần bảo vệ hay không
    public static boolean isProtectedPath(String path) {
        return isAdminPath(path) || isStaffPath(path) || isAuthenticatedUserPath(path);
    }

    // Kiểm tra quyền truy cập của roleName đối với đường dẫn được bảo vệ
    public static boolean hasAccess(String path, String roleName) {
        if (!isProtectedPath(path)) {
            return true;
        }
        if (roleName == null || roleName.isBlank()) {
            return false;
        }
        if (isAdminPath(path)) {
            return ROLE_ADMIN.equals(roleName);
        }
        if (isSalesPath(path)) {
            return SALES_ALLOWED_ROLES.contains(roleName);
        }
        if (isWarehousePath(path)) {
            return WAREHOUSE_ALLOWED_ROLES.contains(roleName);
        }
        if (isTechnicalPath(path)) {
            return TECHNICAL_ALLOWED_ROLES.contains(roleName);
        }
        if (isStaffPath(path)) {
            return STAFF_ALLOWED_ROLES.contains(roleName);
        }
        if (isAuthenticatedUserPath(path)) {
            return AUTHENTICATED_ROLES.contains(roleName);
        }
        return false;
    }

    // Chỉ chấp nhận đường dẫn nội bộ bắt đầu bằng "/", chống Open Redirect
    public static boolean isValidInternalPath(String path) {
        return path != null
                && path.startsWith("/")
                && !path.startsWith("//")
                && !path.contains("://")
                && !path.contains("\\")
                && !path.contains("\r")
                && !path.contains("\n");
    }
}
