package com.coretech.filter;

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

// Kiểm thử đơn vị cơ chế Synchronizer Token chống CSRF của CsrfFilter
class CsrfFilterTest {

    @Test
    void generateTokenVaIsValidToken_hoatDongChinhXac() {
        String t1 = CsrfFilter.generateToken();
        String t2 = CsrfFilter.generateToken();

        assertNotNull(t1);
        assertTrue(t1.length() >= 40, "Token 256-bit Base64URL phải dài tối thiểu 40 ký tự");
        assertNotEquals(t1, t2, "Hai lần sinh token phải khác nhau");

        assertTrue(CsrfFilter.isValidToken(t1, t1));
        assertFalse(CsrfFilter.isValidToken(t1, t2));
        assertFalse(CsrfFilter.isValidToken(t1, null));
        assertFalse(CsrfFilter.isValidToken(t1, ""));
        assertFalse(CsrfFilter.isValidToken(null, t1));
    }

    @Test
    void doFilter_getTrangThuong_sinhTokenTrongSession_nhungBoQuaStaticVaLogout() throws Exception {
        CsrfFilter filter = new CsrfFilter();

        CsrfHarness hHome = new CsrfHarness("GET", "/home", null, null, null, false);
        filter.doFilter(hHome.request, hHome.response, hHome.chain);
        assertTrue(hHome.chainCalled.get());
        assertTrue(hHome.sessionCreated.get());
        assertNotNull(hHome.sessionAttrs.get(CsrfFilter.SESSION_ATTR));

        CsrfHarness hCss = new CsrfHarness("GET", "/assets/css/client.css", null, null, null, false);
        filter.doFilter(hCss.request, hCss.response, hCss.chain);
        assertTrue(hCss.chainCalled.get());
        assertFalse(hCss.sessionCreated.get(), "Tài nguyên tĩnh không được tự tạo session");

        CsrfHarness hLogout = new CsrfHarness("GET", "/logout", null, null, null, false);
        filter.doFilter(hLogout.request, hLogout.response, hLogout.chain);
        assertTrue(hLogout.chainCalled.get());
        assertFalse(hLogout.sessionCreated.get(), "GET /logout không được tự tạo session mới");
    }

    @Test
    void doFilter_postKhongCoSessionHoacThieuSaiToken_biChan403() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        String validToken = CsrfFilter.generateToken();

        // 1. POST không có session
        CsrfHarness hNoSession = new CsrfHarness("POST", "/cart", null, validToken, null, false);
        filter.doFilter(hNoSession.request, hNoSession.response, hNoSession.chain);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, hNoSession.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", hNoSession.forwardedTo.get());
        assertEquals(Boolean.TRUE, hNoSession.requestAttrs.get("csrfError"));
        assertFalse(hNoSession.chainCalled.get());

        // 2. POST có session nhưng thiếu csrfToken
        CsrfHarness hMissing = new CsrfHarness("POST", "/checkout", validToken, null, null, true);
        filter.doFilter(hMissing.request, hMissing.response, hMissing.chain);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, hMissing.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", hMissing.forwardedTo.get());
        assertFalse(hMissing.chainCalled.get());

        // 3. POST có session nhưng sai csrfToken
        CsrfHarness hWrong = new CsrfHarness("POST", "/admin/products", validToken, "invalid-token", null, true);
        filter.doFilter(hWrong.request, hWrong.response, hWrong.chain);
        assertEquals(HttpServletResponse.SC_FORBIDDEN, hWrong.status.get());
        assertEquals("/WEB-INF/views/common/403.jsp", hWrong.forwardedTo.get());
        assertFalse(hWrong.chainCalled.get());
    }

    @Test
    void doFilter_postTokenHopLeTuParamHoacHeader_duocChoQua() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        String validToken = CsrfFilter.generateToken();

        CsrfHarness hParam = new CsrfHarness("POST", "/orders", validToken, validToken, null, true);
        filter.doFilter(hParam.request, hParam.response, hParam.chain);
        assertTrue(hParam.chainCalled.get());
        assertEquals(200, hParam.status.get());
        assertNull(hParam.forwardedTo.get());

        CsrfHarness hHeader = new CsrfHarness("POST", "/staff/sales/orders", validToken, null, validToken, true);
        filter.doFilter(hHeader.request, hHeader.response, hHeader.chain);
        assertTrue(hHeader.chainCalled.get());
        assertEquals(200, hHeader.status.get());
    }

    @Test
    void rotateToken_capNhatTokenMoiTrongSession() {
        String oldToken = CsrfFilter.generateToken();
        CsrfHarness h = new CsrfHarness("GET", "/login", oldToken, null, null, true);
        HttpSession session = h.request.getSession(false);

        String rotated = CsrfFilter.rotateToken(session);
        assertNotNull(rotated);
        assertNotEquals(oldToken, rotated);
        assertEquals(rotated, h.sessionAttrs.get(CsrfFilter.SESSION_ATTR));
    }

    private static class CsrfHarness {
        final Map<String, Object> sessionAttrs = new HashMap<>();
        final Map<String, Object> requestAttrs = new HashMap<>();
        final AtomicBoolean hasSession;
        final AtomicBoolean sessionCreated = new AtomicBoolean(false);
        final AtomicBoolean chainCalled = new AtomicBoolean(false);
        final AtomicInteger status = new AtomicInteger(200);
        final AtomicReference<String> forwardedTo = new AtomicReference<>();

        final HttpServletRequest request;
        final HttpServletResponse response;
        final FilterChain chain;

        CsrfHarness(String method, String servletPath, String sessionToken,
                    String paramToken, String headerToken, boolean existingSession) {
            this.hasSession = new AtomicBoolean(existingSession);
            if (existingSession && sessionToken != null) {
                sessionAttrs.put(CsrfFilter.SESSION_ATTR, sessionToken);
            }

            HttpSession sessionProxy = (HttpSession) Proxy.newProxyInstance(
                    CsrfHarness.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, m, args) -> switch (m.getName()) {
                        case "getAttribute" -> sessionAttrs.get((String) args[0]);
                        case "setAttribute" -> {
                            sessionAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        default -> null;
                    }
            );

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    CsrfHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, m, args) -> switch (m.getName()) {
                        case "getMethod" -> method;
                        case "getServletPath" -> servletPath;
                        case "getPathInfo" -> null;
                        case "getParameter" -> CsrfFilter.PARAM_NAME.equals(args[0]) ? paramToken : null;
                        case "getHeader" -> CsrfFilter.HEADER_NAME.equals(args[0]) ? headerToken : null;
                        case "setAttribute" -> {
                            requestAttrs.put((String) args[0], args[1]);
                            yield null;
                        }
                        case "getSession" -> {
                            boolean create = args == null || args.length == 0 || Boolean.TRUE.equals(args[0]);
                            if (hasSession.get()) {
                                yield sessionProxy;
                            }
                            if (create) {
                                hasSession.set(true);
                                sessionCreated.set(true);
                                yield sessionProxy;
                            }
                            yield null;
                        }
                        case "getRequestDispatcher" -> {
                            String target = (String) args[0];
                            yield (RequestDispatcher) Proxy.newProxyInstance(
                                    CsrfHarness.class.getClassLoader(),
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
                    CsrfHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, m, args) -> {
                        if ("setStatus".equals(m.getName())) {
                            status.set((Integer) args[0]);
                        }
                        return null;
                    }
            );

            this.chain = (req, res) -> chainCalled.set(true);
        }
    }
}
