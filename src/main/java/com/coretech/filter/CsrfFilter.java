package com.coretech.filter;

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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

// Bộ lọc chống tấn công CSRF theo cơ chế Synchronizer Token (SecureRandom 256-bit) cho toàn bộ request thay đổi trạng thái
@WebFilter(filterName = "CsrfFilter", urlPatterns = {"/*"})
public class CsrfFilter implements Filter {

    public static final String SESSION_ATTR = "csrfToken";
    public static final String PARAM_NAME = "csrfToken";
    public static final String HEADER_NAME = "X-CSRF-Token";

    private static final int TOKEN_BYTE_LENGTH = 32;
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final Set<String> STATE_CHANGING_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Logger LOGGER = Logger.getLogger(CsrfFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String method = httpRequest.getMethod();
        String normalizedMethod = (method != null) ? method.toUpperCase(Locale.ROOT) : "GET";
        String path = AuthFilter.buildInternalRequestPath(
                httpRequest.getServletPath(), httpRequest.getPathInfo());

        if (STATE_CHANGING_METHODS.contains(normalizedMethod)) {
            HttpSession session = httpRequest.getSession(false);
            String expectedToken = (session != null) ? (String) session.getAttribute(SESSION_ATTR) : null;
            String providedToken = extractProvidedToken(httpRequest);

            if (!isValidToken(expectedToken, providedToken)) {
                LOGGER.log(Level.WARNING, "Tu choi request nghi van CSRF: {0} {1}",
                        new Object[]{normalizedMethod, path});
                httpResponse.setStatus(HttpServletResponse.SC_FORBIDDEN);
                httpRequest.setAttribute("csrfError", true);
                httpRequest.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
                return;
            }
            chain.doFilter(request, response);
            return;
        }

        // Các request an toàn (GET/HEAD): đảm bảo session có sẵn csrfToken để render vào mọi form POST
        if (!isStaticResource(path) && !"/logout".equals(path)) {
            HttpSession session = httpRequest.getSession(true);
            ensureToken(session);
        }

        chain.doFilter(request, response);
    }

    // Sinh chuỗi token ngẫu nhiên 256-bit an toàn bằng SecureRandom (Base64URL không padding)
    public static String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // Lấy token hiện có trong session hoặc khởi tạo mới nếu chưa có
    public static String ensureToken(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        String fresh = generateToken();
        session.setAttribute(SESSION_ATTR, fresh);
        return fresh;
    }

    // Xoay vòng token mới (gọi ngay sau khi đăng nhập thành công để chống pre-login CSRF fixation)
    public static String rotateToken(HttpSession session) {
        if (session == null) {
            return null;
        }
        String fresh = generateToken();
        session.setAttribute(SESSION_ATTR, fresh);
        return fresh;
    }

    // So khớp token theo thời gian hằng (constant-time) nhằm chống timing attack
    public static boolean isValidToken(String expected, String provided) {
        if (expected == null || expected.isBlank() || provided == null || provided.isBlank()) {
            return false;
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] providedBytes = provided.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, providedBytes);
    }

    // Bỏ qua tạo session cho tài nguyên tĩnh (CSS, JS, ảnh, font)
    public static boolean isStaticResource(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.startsWith("/assets/")
                || lower.endsWith(".css")
                || lower.endsWith(".js")
                || lower.endsWith(".png")
                || lower.endsWith(".jpg")
                || lower.endsWith(".jpeg")
                || lower.endsWith(".gif")
                || lower.endsWith(".svg")
                || lower.endsWith(".ico")
                || lower.endsWith(".webp")
                || lower.endsWith(".woff")
                || lower.endsWith(".woff2");
    }

    private String extractProvidedToken(HttpServletRequest request) {
        String param = request.getParameter(PARAM_NAME);
        if (param != null && !param.isBlank()) {
            return param.trim();
        }
        String header = request.getHeader(HEADER_NAME);
        if (header != null && !header.isBlank()) {
            return header.trim();
        }
        return null;
    }
}
