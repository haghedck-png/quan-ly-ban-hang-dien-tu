package com.coretech.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị các HTTP Security Headers và Cache-Control của SecurityHeadersFilter
class SecurityHeadersFilterTest {

    @Test
    void doFilter_trangCongKhai_ganDu3SecurityHeadersChuan() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter();
        HeaderHarness h = new HeaderHarness("/products");

        filter.doFilter(h.request, h.response, h.chain);

        assertTrue(h.chainCalled.get());
        assertEquals("nosniff", h.headers.get("X-Content-Type-Options"));
        assertEquals("DENY", h.headers.get("X-Frame-Options"));
        assertEquals("strict-origin-when-cross-origin", h.headers.get("Referrer-Policy"));
        assertNull(h.headers.get("Cache-Control"), "Trang công khai không bị ép Cache-Control: no-store");
    }

    @Test
    void doFilter_duongDanNhayCam_ganThemCacheControlNoStore() throws Exception {
        SecurityHeadersFilter filter = new SecurityHeadersFilter();
        String[] sensitivePaths = {
                "/admin/products", "/staff/sales/orders", "/staff/warehouse",
                "/staff/technical", "/checkout", "/orders", "/login"
        };

        for (String path : sensitivePaths) {
            HeaderHarness h = new HeaderHarness(path);
            filter.doFilter(h.request, h.response, h.chain);

            assertTrue(h.chainCalled.get(), "Phải cho qua chain cho " + path);
            assertEquals("nosniff", h.headers.get("X-Content-Type-Options"));
            assertEquals("DENY", h.headers.get("X-Frame-Options"));
            assertEquals("strict-origin-when-cross-origin", h.headers.get("Referrer-Policy"));
            assertEquals("no-cache, no-store, must-revalidate", h.headers.get("Cache-Control"),
                    "Đường dẫn nhạy cảm " + path + " phải có Cache-Control no-store");
            assertEquals("no-cache", h.headers.get("Pragma"));
            assertEquals(0L, h.dateHeaders.get("Expires"));
        }
    }

    private static class HeaderHarness {
        final Map<String, String> headers = new HashMap<>();
        final Map<String, Long> dateHeaders = new HashMap<>();
        final AtomicBoolean chainCalled = new AtomicBoolean(false);
        final HttpServletRequest request;
        final HttpServletResponse response;
        final FilterChain chain;

        HeaderHarness(String servletPath) {
            this.request = (HttpServletRequest) Proxy.newProxyInstance(
                    HeaderHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletRequest.class},
                    (proxy, m, args) -> switch (m.getName()) {
                        case "getServletPath" -> servletPath;
                        case "getPathInfo" -> null;
                        default -> null;
                    }
            );
            this.response = (HttpServletResponse) Proxy.newProxyInstance(
                    HeaderHarness.class.getClassLoader(),
                    new Class<?>[]{HttpServletResponse.class},
                    (proxy, m, args) -> switch (m.getName()) {
                        case "setHeader" -> {
                            headers.put((String) args[0], (String) args[1]);
                            yield null;
                        }
                        case "setDateHeader" -> {
                            dateHeaders.put((String) args[0], ((Number) args[1]).longValue());
                            yield null;
                        }
                        default -> null;
                    }
            );
            this.chain = (req, res) -> chainCalled.set(true);
        }
    }
}
