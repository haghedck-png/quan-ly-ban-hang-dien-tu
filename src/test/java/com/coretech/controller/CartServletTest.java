package com.coretech.controller;

import com.coretech.dao.ProductDAO;
import com.coretech.entity.Product;
import com.coretech.model.CartItemView;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử đơn vị cho CartServlet (xem giỏ, thêm/cập nhật/xóa/xóa hết, chặn vượt tồn kho/ngừng bán, chống Open Redirect & lỗi JPA)
class CartServletTest {

    @Test
    void doGet_gioCoSanPham_napGiaTuoiVaDieuChinhTonKhoNgungBan() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        Product mouse = new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 50, true);
        mouse.setCategoryName("Chuột");
        Product laptop = new Product(4, 9, "Lenovo LOQ 15IRH8", "RTX 3050", new BigDecimal("25890000"), 2, true);
        laptop.setCategoryName("Laptop gaming");
        Product outOfStock = new Product(5, 9, "MSI Katana 15", "RTX 4060", new BigDecimal("34900000"), 0, true);
        pDao.byId.put(9, mouse);
        pDao.byId.put(4, laptop);
        pDao.byId.put(5, outOfStock);
        // ID 12 ngừng bán -> không có trong map (findPublicById trả null)

        Map<String, Object> sessionAttrs = new HashMap<>();
        Map<Integer, Integer> rawCart = new LinkedHashMap<>();
        rawCart.put(9, 2);   // hợp lệ: 800.000
        rawCart.put(4, 5);   // vượt kho (còn 2) -> kẹp về 2: 51.780.000
        rawCart.put(5, 1);   // hết hàng -> tự gỡ
        rawCart.put(12, 1);  // ngừng bán -> tự gỡ
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, rawCart);

        ServletHarness h = new ServletHarness(Map.of(), sessionAttrs);
        new CartServlet(pDao).doGet(h.request, h.response);

        assertEquals("/WEB-INF/views/client/cart.jsp", h.forwardedTo.get());
        @SuppressWarnings("unchecked")
        List<CartItemView> items = (List<CartItemView>) h.reqAttrs.get("cartItems");
        assertEquals(2, items.size());
        assertEquals(4, h.reqAttrs.get("cartTotalItems"));
        assertEquals(0, new BigDecimal("52580000").compareTo((BigDecimal) h.reqAttrs.get("cartSubtotal")));
        assertEquals(true, h.reqAttrs.get("requiresApproval"));
        @SuppressWarnings("unchecked")
        List<String> warnings = (List<String>) h.reqAttrs.get("cartWarnings");
        assertEquals(3, warnings.size());
        assertEquals(4, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));
    }

    @Test
    void doPost_addHopLeVaChongOpenRedirect() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        Product mouse = new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 10, true);
        pDao.byId.put(9, mouse);

        Map<String, Object> sessionAttrs = new HashMap<>();
        ServletHarness h1 = new ServletHarness(
                Map.of("action", "add", "productId", "9", "quantity", "2"),
                sessionAttrs);
        new CartServlet(pDao).doPost(h1.request, h1.response);

        assertEquals("/QLBHDT/cart?message=added", h1.redirectedTo.get());
        assertEquals(2, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));

        // Thêm tiếp với redirect=detail -> quay lại trang chi tiết đúng whitelist
        ServletHarness h2 = new ServletHarness(
                Map.of("action", "add", "productId", "9", "quantity", "1", "redirect", "detail"),
                sessionAttrs);
        new CartServlet(pDao).doPost(h2.request, h2.response);
        assertEquals("/QLBHDT/product-detail?id=9&cart=added", h2.redirectedTo.get());
        assertEquals(3, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));

        // Cố tình chèn Open Redirect -> bỏ qua, chỉ chuyển về /cart?message=added
        ServletHarness hEvil = new ServletHarness(
                Map.of("action", "add", "productId", "9", "quantity", "1", "redirect", "https://evil.example"),
                sessionAttrs);
        new CartServlet(pDao).doPost(hEvil.request, hEvil.response);
        assertEquals("/QLBHDT/cart?message=added", hEvil.redirectedTo.get());
        assertEquals(4, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));
    }

    @Test
    void doPost_addVuotTonKhoHetHangNgungBan_biChan() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(5, new Product(5, 9, "MSI Katana 15", "RTX 4060", new BigDecimal("34900000"), 0, true));
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 3, true));

        // Sản phẩm hết hàng (ID 5)
        Map<String, Object> s1 = new HashMap<>();
        ServletHarness hOut = new ServletHarness(Map.of("action", "add", "productId", "5", "quantity", "1"), s1);
        new CartServlet(pDao).doPost(hOut.request, hOut.response);
        assertEquals("/QLBHDT/cart?error=stock", hOut.redirectedTo.get());
        assertNotNull(s1.get(CartServlet.SESSION_FLASH_ERROR_KEY));
        assertNull(s1.get(CartServlet.SESSION_CART_KEY));

        // Sản phẩm ngừng bán (ID 12 -> null)
        Map<String, Object> s2 = new HashMap<>();
        ServletHarness hUnavail = new ServletHarness(Map.of("action", "add", "productId", "12", "quantity", "1"), s2);
        new CartServlet(pDao).doPost(hUnavail.request, hUnavail.response);
        assertEquals("/QLBHDT/cart?error=unavailable", hUnavail.redirectedTo.get());
        assertNull(s2.get(CartServlet.SESSION_CART_KEY));

        // Đặt vượt tồn kho (ID 9 còn 3, thêm 5)
        Map<String, Object> s3 = new HashMap<>();
        ServletHarness hOver = new ServletHarness(Map.of("action", "add", "productId", "9", "quantity", "5"), s3);
        new CartServlet(pDao).doPost(hOver.request, hOver.response);
        assertEquals("/QLBHDT/cart?error=stock", hOver.redirectedTo.get());
        assertTrue(s3.get(CartServlet.SESSION_FLASH_ERROR_KEY).toString().contains("tối đa 3"));
        assertNull(s3.get(CartServlet.SESSION_CART_KEY));
    }

    @Test
    void doPost_updateRemoveClear_xuLyChinhXacVaChanVuotKho() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.byId.put(9, new Product(9, 4, "Chuột Logitech G102", "8000 DPI", new BigDecimal("400000"), 5, true));
        pDao.byId.put(10, new Product(10, 5, "Bàn phím cơ Akko 3068", "Hot-swap", new BigDecimal("1500000"), 10, true));

        Map<String, Object> sessionAttrs = new HashMap<>();
        Map<Integer, Integer> cart = new LinkedHashMap<>();
        cart.put(9, 2);
        cart.put(10, 1);
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, cart);
        sessionAttrs.put(CartServlet.SESSION_CART_TOTAL_KEY, 3);

        // Update vượt kho -> chặn, giữ nguyên 3
        ServletHarness hOver = new ServletHarness(
                Map.of("action", "update", "productId", "9", "quantity", "9"),
                sessionAttrs);
        new CartServlet(pDao).doPost(hOver.request, hOver.response);
        assertEquals("/QLBHDT/cart?error=stock", hOver.redirectedTo.get());
        assertEquals(3, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));

        // Update hợp lệ -> 4 + 1 = 5
        ServletHarness hOk = new ServletHarness(
                Map.of("action", "update", "productId", "9", "quantity", "4"),
                sessionAttrs);
        new CartServlet(pDao).doPost(hOk.request, hOk.response);
        assertEquals("/QLBHDT/cart?message=updated", hOk.redirectedTo.get());
        assertEquals(5, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));

        // Update quantity = 0 -> gỡ món 9, còn 1
        ServletHarness hZero = new ServletHarness(
                Map.of("action", "update", "productId", "9", "quantity", "0"),
                sessionAttrs);
        new CartServlet(pDao).doPost(hZero.request, hZero.response);
        assertEquals("/QLBHDT/cart?message=removed", hZero.redirectedTo.get());
        assertEquals(1, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));

        // Remove trực tiếp bằng action=remove -> gỡ món 10, còn 0
        ServletHarness hRemove = new ServletHarness(
                Map.of("action", "remove", "productId", "10"),
                sessionAttrs);
        new CartServlet(pDao).doPost(hRemove.request, hRemove.response);
        assertEquals("/QLBHDT/cart?message=removed", hRemove.redirectedTo.get());
        assertEquals(0, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));
        assertNull(sessionAttrs.get(CartServlet.SESSION_CART_KEY));

        // Nạp lại 1 món rồi clear -> rỗng hoàn toàn
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 2)));
        sessionAttrs.put(CartServlet.SESSION_CART_TOTAL_KEY, 2);
        ServletHarness hClear = new ServletHarness(Map.of("action", "clear"), sessionAttrs);
        new CartServlet(pDao).doPost(hClear.request, hClear.response);
        assertEquals("/QLBHDT/cart?message=cleared", hClear.redirectedTo.get());
        assertEquals(0, sessionAttrs.get(CartServlet.SESSION_CART_TOTAL_KEY));
        assertNull(sessionAttrs.get(CartServlet.SESSION_CART_KEY));
    }

    @Test
    void doGetVaDoPost_loiJPA_khongVang500() throws Exception {
        StubProductDAO pDao = new StubProductDAO();
        pDao.throwOnRead = new PersistenceException("Simulated DB down");

        Map<String, Object> sessionAttrs = new HashMap<>();
        sessionAttrs.put(CartServlet.SESSION_CART_KEY, new LinkedHashMap<>(Map.of(9, 1)));

        ServletHarness hGet = new ServletHarness(Map.of(), sessionAttrs);
        assertDoesNotThrow(() -> new CartServlet(pDao).doGet(hGet.request, hGet.response));
        assertEquals("/WEB-INF/views/client/cart.jsp", hGet.forwardedTo.get());
        assertNotNull(hGet.reqAttrs.get("error"));

        ServletHarness hPost = new ServletHarness(
                Map.of("action", "add", "productId", "9", "quantity", "1"),
                sessionAttrs);
        assertDoesNotThrow(() -> new CartServlet(pDao).doPost(hPost.request, hPost.response));
        assertEquals("/QLBHDT/cart?error=system", hPost.redirectedTo.get());
        assertNotNull(sessionAttrs.get(CartServlet.SESSION_FLASH_ERROR_KEY));
    }

    private static class StubProductDAO extends ProductDAO {
        final Map<Integer, Product> byId = new HashMap<>();
        RuntimeException throwOnRead;

        @Override
        public Product findPublicById(int productId) {
            if (throwOnRead != null) {
                throw throwOnRead;
            }
            return byId.get(productId);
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
                            case "removeAttribute":
                                sessionAttrs.remove(args[0]);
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
