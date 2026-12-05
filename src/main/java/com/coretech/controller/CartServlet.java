package com.coretech.controller;

import com.coretech.dao.ProductDAO;
import com.coretech.entity.Order;
import com.coretech.entity.Product;
import com.coretech.model.CartItemView;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller quản lý giỏ hàng trong HttpSession (/cart: xem, thêm, cập nhật, xóa món, xóa hết)
@WebServlet("/cart")
public class CartServlet extends HttpServlet {

    public static final String SESSION_CART_KEY = "cart";
    public static final String SESSION_CART_TOTAL_KEY = "cartTotalItems";
    public static final String SESSION_FLASH_ERROR_KEY = "cartFlashError";
    public static final String SESSION_FLASH_NOTICE_KEY = "cartFlashNotice";

    private static final String CART_VIEW = "/WEB-INF/views/client/cart.jsp";
    private static final int MAX_ADD_QUANTITY = 99;
    private static final Logger LOGGER = Logger.getLogger(CartServlet.class.getName());

    private final ProductDAO productDAO;

    public CartServlet() {
        this(new ProductDAO());
    }

    public CartServlet(ProductDAO productDAO) {
        this.productDAO = productDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        consumeFlashMessages(session, request);

        List<CartItemView> cartItems = new ArrayList<>();
        List<String> cartWarnings = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;

        try {
            Map<Integer, Integer> sessionCart = getSessionCartCopy(session);
            if (!sessionCart.isEmpty()) {
                CartHydrationResult hydrated = hydrateCartFromDatabase(sessionCart, productDAO);
                cartItems = hydrated.items;
                cartWarnings = hydrated.warnings;
                subtotal = hydrated.subtotal;
                totalItems = hydrated.totalItems;

                // Đồng bộ lại session để badge số lượng luôn khớp thực tế (kể cả khi không điều chỉnh món)
                if (session != null) {
                    if (hydrated.modified) {
                        syncCartSession(session, hydrated.cleanedCart);
                    } else {
                        session.setAttribute(SESSION_CART_TOTAL_KEY, totalItems);
                    }
                }
            } else if (session != null) {
                session.setAttribute(SESSION_CART_TOTAL_KEY, 0);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CartServlet (doGet)", e);
            request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải giỏ hàng, vui lòng thử lại sau.");
        }

        request.setAttribute("cartItems", cartItems);
        request.setAttribute("cartWarnings", cartWarnings);
        request.setAttribute("cartSubtotal", subtotal);
        request.setAttribute("cartTotalItems", totalItems);
        request.setAttribute("requiresApproval", subtotal.compareTo(Order.APPROVAL_THRESHOLD) >= 0);
        request.getRequestDispatcher(CART_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String normalizedAction = (action != null) ? action.trim().toLowerCase() : "";

        try {
            switch (normalizedAction) {
                case "add":
                    handleAdd(request, response);
                    break;
                case "update":
                    handleUpdate(request, response);
                    break;
                case "remove":
                    handleRemove(request, response);
                    break;
                case "clear":
                    handleClear(request, response);
                    break;
                default:
                    response.sendRedirect(request.getContextPath() + "/cart?error=invalid");
                    break;
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CartServlet (doPost: " + normalizedAction + ")", e);
            HttpSession session = request.getSession(true);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.");
            response.sendRedirect(request.getContextPath() + "/cart?error=system");
        }
    }

    private void handleAdd(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ctx = request.getContextPath();
        Integer productId = parsePositiveInt(request.getParameter("productId"));
        if (productId == null) {
            response.sendRedirect(ctx + "/cart?error=invalid");
            return;
        }

        boolean returnToDetail = "detail".equals(request.getParameter("redirect"));
        Integer quantity = parseQuantityForAdd(request.getParameter("quantity"));
        HttpSession session = request.getSession(true);

        if (quantity == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Số lượng thêm vào giỏ phải là số nguyên từ 1 đến " + MAX_ADD_QUANTITY + ".");
            response.sendRedirect(buildSafeAddRedirect(ctx, productId, returnToDetail, false));
            return;
        }

        Product product = productDAO.findPublicById(productId);
        if (product == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.");
            response.sendRedirect(ctx + "/cart?error=unavailable");
            return;
        }

        if (product.getStockQuantity() <= 0) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Sản phẩm \"" + product.getProductName() + "\" hiện đã hết hàng.");
            response.sendRedirect(buildSafeAddRedirect(ctx, productId, returnToDetail, false));
            return;
        }

        Map<Integer, Integer> cart = getSessionCartCopy(session);
        int existingQty = cart.getOrDefault(productId, 0);
        long combinedQty = (long) existingQty + quantity;
        if (combinedQty > product.getStockQuantity()) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Sản phẩm \"" + product.getProductName() + "\" chỉ còn tối đa "
                            + product.getStockQuantity() + " sản phẩm trong kho"
                            + (existingQty > 0 ? " (giỏ hàng đang có " + existingQty + ")." : "."));
            response.sendRedirect(buildSafeAddRedirect(ctx, productId, returnToDetail, false));
            return;
        }

        cart.put(productId, (int) combinedQty);
        syncCartSession(session, cart);
        session.setAttribute(SESSION_FLASH_NOTICE_KEY,
                "Đã thêm " + quantity + " x \"" + product.getProductName() + "\" vào giỏ hàng.");
        response.sendRedirect(buildSafeAddRedirect(ctx, productId, returnToDetail, true));
    }

    private void handleUpdate(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ctx = request.getContextPath();
        Integer productId = parsePositiveInt(request.getParameter("productId"));
        Integer quantity = parseInteger(request.getParameter("quantity"));
        if (productId == null || quantity == null) {
            response.sendRedirect(ctx + "/cart?error=invalid");
            return;
        }

        HttpSession session = request.getSession(true);
        Map<Integer, Integer> cart = getSessionCartCopy(session);

        if (quantity <= 0) {
            cart.remove(productId);
            syncCartSession(session, cart);
            response.sendRedirect(ctx + "/cart?message=removed");
            return;
        }

        Product product = productDAO.findPublicById(productId);
        if (product == null || product.getStockQuantity() <= 0) {
            cart.remove(productId);
            syncCartSession(session, cart);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Sản phẩm không còn kinh doanh hoặc đã hết hàng nên đã được gỡ khỏi giỏ.");
            response.sendRedirect(ctx + "/cart?error=stock");
            return;
        }

        if (quantity > product.getStockQuantity()) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Sản phẩm \"" + product.getProductName() + "\" chỉ còn tối đa "
                            + product.getStockQuantity() + " sản phẩm trong kho.");
            response.sendRedirect(ctx + "/cart?error=stock");
            return;
        }

        cart.put(productId, quantity);
        syncCartSession(session, cart);
        response.sendRedirect(ctx + "/cart?message=updated");
    }

    private void handleRemove(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String ctx = request.getContextPath();
        Integer productId = parsePositiveInt(request.getParameter("productId"));
        if (productId == null) {
            response.sendRedirect(ctx + "/cart?error=invalid");
            return;
        }

        HttpSession session = request.getSession(false);
        if (session != null) {
            Map<Integer, Integer> cart = getSessionCartCopy(session);
            cart.remove(productId);
            syncCartSession(session, cart);
        }
        response.sendRedirect(ctx + "/cart?message=removed");
    }

    private void handleClear(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            clearCartSession(session);
        }
        response.sendRedirect(request.getContextPath() + "/cart?message=cleared");
    }

    // Điều hướng whitelist tuyệt đối sau khi thêm giỏ hàng (chống Open Redirect)
    private String buildSafeAddRedirect(String ctx, int productId, boolean returnToDetail, boolean success) {
        if (returnToDetail) {
            return ctx + "/product-detail?id=" + productId + (success ? "&cart=added" : "&cart=error");
        }
        return ctx + (success ? "/cart?message=added" : "/cart?error=stock");
    }

    private void consumeFlashMessages(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object flashError = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (flashError != null) {
            request.setAttribute("error", flashError.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
        Object flashNotice = session.getAttribute(SESSION_FLASH_NOTICE_KEY);
        if (flashNotice != null) {
            request.setAttribute("successNotice", flashNotice.toString());
            session.removeAttribute(SESSION_FLASH_NOTICE_KEY);
        }
    }

    // Nạp tươi danh sách sản phẩm trong giỏ từ DB, lọc món hết hàng/ngừng bán và kẹp tồn kho
    public static CartHydrationResult hydrateCartFromDatabase(Map<Integer, Integer> rawCart, ProductDAO productDAO) {
        List<CartItemView> items = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<Integer, Integer> cleaned = new LinkedHashMap<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalItems = 0;
        boolean modified = false;

        for (Map.Entry<Integer, Integer> entry : rawCart.entrySet()) {
            Integer productId = entry.getKey();
            Integer rawQty = entry.getValue();
            if (productId == null || productId <= 0 || rawQty == null || rawQty <= 0) {
                modified = true;
                continue;
            }

            Product product = productDAO.findPublicById(productId);
            if (product == null) {
                modified = true;
                warnings.add("Sản phẩm #" + productId + " đã ngừng kinh doanh và được tự động gỡ khỏi giỏ hàng.");
                continue;
            }
            if (product.getStockQuantity() <= 0) {
                modified = true;
                warnings.add("Sản phẩm \"" + product.getProductName() + "\" hiện đã hết hàng và được tự động gỡ khỏi giỏ.");
                continue;
            }

            int effectiveQty = rawQty;
            if (effectiveQty > product.getStockQuantity()) {
                effectiveQty = product.getStockQuantity();
                modified = true;
                warnings.add("Số lượng \"" + product.getProductName() + "\" đã được điều chỉnh về tối đa "
                        + effectiveQty + " theo tồn kho hiện tại.");
            }

            cleaned.put(productId, effectiveQty);
            CartItemView view = new CartItemView(product, effectiveQty);
            items.add(view);
            subtotal = subtotal.add(view.getLineTotal());
            totalItems += effectiveQty;
        }

        return new CartHydrationResult(items, warnings, cleaned, subtotal, totalItems, modified);
    }

    // Lấy bản sao an toàn của Map giỏ hàng trong session
    public static Map<Integer, Integer> getSessionCartCopy(HttpSession session) {
        Map<Integer, Integer> copy = new LinkedHashMap<>();
        if (session == null) {
            return copy;
        }
        Object raw = session.getAttribute(SESSION_CART_KEY);
        if (raw instanceof Map<?, ?>) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) raw).entrySet()) {
                if (entry.getKey() instanceof Integer && entry.getValue() instanceof Integer) {
                    int productId = (Integer) entry.getKey();
                    int qty = (Integer) entry.getValue();
                    if (productId > 0 && qty > 0) {
                        copy.put(productId, qty);
                    }
                }
            }
        }
        return copy;
    }

    // Đồng bộ Map giỏ hàng và tổng số lượng vào session
    public static void syncCartSession(HttpSession session, Map<Integer, Integer> cart) {
        if (session == null) {
            return;
        }
        if (cart == null || cart.isEmpty()) {
            clearCartSession(session);
            return;
        }
        int total = 0;
        Map<Integer, Integer> clean = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            Integer id = entry.getKey();
            Integer qty = entry.getValue();
            if (id != null && id > 0 && qty != null && qty > 0) {
                clean.put(id, qty);
                total += qty;
            }
        }
        if (clean.isEmpty()) {
            clearCartSession(session);
        } else {
            session.setAttribute(SESSION_CART_KEY, clean);
            session.setAttribute(SESSION_CART_TOTAL_KEY, total);
        }
    }

    // Xóa sạch giỏ hàng khỏi session
    public static void clearCartSession(HttpSession session) {
        if (session == null) {
            return;
        }
        session.removeAttribute(SESSION_CART_KEY);
        session.setAttribute(SESSION_CART_TOTAL_KEY, 0);
    }

    private Integer parsePositiveInt(String raw) {
        Integer value = parseInteger(raw);
        return (value != null && value > 0) ? value : null;
    }

    private Integer parseQuantityForAdd(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 1;
        }
        Integer value = parseInteger(raw);
        if (value == null || value < 1 || value > MAX_ADD_QUANTITY) {
            return null;
        }
        return value;
    }

    private Integer parseInteger(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Kết quả đồng bộ giỏ hàng với dữ liệu thực tế trong DB
    public static class CartHydrationResult {
        public final List<CartItemView> items;
        public final List<String> warnings;
        public final Map<Integer, Integer> cleanedCart;
        public final BigDecimal subtotal;
        public final int totalItems;
        public final boolean modified;

        public CartHydrationResult(List<CartItemView> items,
                                   List<String> warnings,
                                   Map<Integer, Integer> cleanedCart,
                                   BigDecimal subtotal,
                                   int totalItems,
                                   boolean modified) {
            this.items = items;
            this.warnings = warnings;
            this.cleanedCart = cleanedCart;
            this.subtotal = subtotal;
            this.totalItems = totalItems;
            this.modified = modified;
        }
    }
}
