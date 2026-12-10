package com.coretech.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

// Bộ lọc gắn các HTTP Security Headers chuẩn OWASP cho mọi phản hồi và chống cache ở đường dẫn nhạy cảm
@WebFilter(filterName = "SecurityHeadersFilter", urlPatterns = {"/*"})
public class SecurityHeadersFilter implements Filter {

    public static final String HEADER_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";
    public static final String HEADER_FRAME_OPTIONS = "X-Frame-Options";
    public static final String HEADER_REFERRER_POLICY = "Referrer-Policy";

    public static final String VALUE_NOSNIFF = "nosniff";
    public static final String VALUE_DENY = "DENY";
    public static final String VALUE_REFERRER_POLICY = "strict-origin-when-cross-origin";
    public static final String VALUE_NO_CACHE = "no-cache, no-store, must-revalidate";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        // Gắn header phòng thủ XSS sniffing, Clickjacking và rò rỉ Referrer
        httpResponse.setHeader(HEADER_CONTENT_TYPE_OPTIONS, VALUE_NOSNIFF);
        httpResponse.setHeader(HEADER_FRAME_OPTIONS, VALUE_DENY);
        httpResponse.setHeader(HEADER_REFERRER_POLICY, VALUE_REFERRER_POLICY);

        // Chống lưu cache trình duyệt cho các đường dẫn nội bộ / nhạy cảm
        String path = AuthFilter.buildInternalRequestPath(
                httpRequest.getServletPath(), httpRequest.getPathInfo());
        if (isSensitivePath(path)) {
            httpResponse.setHeader("Cache-Control", VALUE_NO_CACHE);
            httpResponse.setHeader("Pragma", "no-cache");
            httpResponse.setDateHeader("Expires", 0);
        }

        chain.doFilter(request, response);
    }

    // Nhận diện đường dẫn nhạy cảm cần gắn Cache-Control: no-store
    public static boolean isSensitivePath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        return AuthFilter.isProtectedPath(path)
                || "/login".equals(path)
                || "/register".equals(path)
                || "/logout".equals(path);
    }
}
