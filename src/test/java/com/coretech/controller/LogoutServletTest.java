package com.coretech.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị hành vi hủy phiên và chuyển hướng của LogoutServlet
class LogoutServletTest {

    @Test
    void doPost_coSession_invalidateSessionVaChuyenHuongVeLogin() throws Exception {
        LogoutHarness h = new LogoutHarness("/QLBHDT_war_exploded", true);
        new LogoutServlet().doPost(h.request, h.response);

        assertTrue(h.invalidated.get(), "Phải gọi session.invalidate() khi có phiên");
        assertFalse(h.sessionCreated.get(), "Không được tạo mới session khi đăng xuất");
        assertEquals("no-cache, no-store, must-revalidate", h.headers.get("Cache-Control"));
        assertEquals("/QLBHDT_war_exploded/login?message=logged_out", h.redirectedTo.get());
    }

    @Test
    void doGet_khongCoSession_khongTaoSessionMoiVaVanChuyenHuongAnToan() throws Exception {
        LogoutHarness h = new LogoutHarness("/QLBHDT", false);
        new LogoutServlet().doGet(h.request, h.response);

        assertFalse(h.invalidated.get());
        assertFalse(h.sessionCreated.get(), "getSession(false) không được tạo session mới");
        assertEquals("/QLBHDT/login?message=logged_out", h.redirectedTo.get());
    }

    private static class LogoutHarness {
        final AtomicBoolean invalidated = new AtomicBoolean(false);
        final AtomicBoolean sessionCreated = new AtomicBoolean(false);
        final AtomicReference<String> redirectedTo = new AtomicReference<>();
        final Map<String, String> headers = new HashMap<>();

        final HttpServletRequest request;
        final HttpServletResponse response;

        LogoutHarness(String contextPath, boolean existingSession) {
            HttpSession sessionProxy = (HttpSession) Proxy.newProxyInstance(
                    LogoutHarness.class.getClassLoader(),
                    new Class<?>[]{HttpSession.class},
                    (proxy, method, args) -> {
                        if ("invalidate".equals(method.getName())) {
                            invalidated.set(true);
                        }
                        return null;
                    }
            );

            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    LogoutHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "getContextPath" -> contextPath;
                        case "getSession" -> {
                            boolean create = args == null || args.length == 0 || Boolean.TRUE.equals(args[0]);
                            if (existingSession) {
                                yield sessionProxy;
                            }
                            if (create) {
                                sessionCreated.set(true);
                                yield sessionProxy;
                            }
                            yield null;
                        }
                        default -> null;
                    }
            );

            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    LogoutHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setHeader" -> {
                            headers.put((String) args[0], (String) args[1]);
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
