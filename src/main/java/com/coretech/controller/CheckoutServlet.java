package com.coretech.controller;

import com.coretech.dao.OrderDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.dao.PromotionDAO;
import com.coretech.entity.Order;
import com.coretech.entity.Promotion;
import com.coretech.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller đặt hàng (/checkout): bắt buộc đăng nhập, luôn lấy giá & xác thực voucher từ DB, giao dịch nguyên tử và chống IDOR
@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    public static final String SESSION_PROMO_CODE_KEY = "checkoutPromoCode";
    public static final String SESSION_PAYMENT_METHOD_KEY = "checkoutPaymentMethod";
    public static final String SESSION_FLASH_ERROR_KEY = "checkoutFlashError";
    public static final String INVALID_PAYMENT_METHOD_MESSAGE =
            "Phương thức thanh toán không hợp lệ. Vui lòng chọn Thanh toán khi nhận hàng (COD) hoặc Chuyển khoản ngân hàng.";

    private static final String CHECKOUT_VIEW = "/WEB-INF/views/client/checkout.jsp";
    private static final int MIN_ADDRESS_LENGTH = 5;
    private static final int MAX_ADDRESS_LENGTH = 255;
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(CheckoutServlet.class.getName());

    private final ProductDAO productDAO;
    private final OrderDAO orderDAO;
    private final PromotionDAO promotionDAO;

    public CheckoutServlet() {
        this(new ProductDAO(), new OrderDAO(), new PromotionDAO());
    }

    // Giữ nguyên constructor 2 tham số để 100% unit test cũ không bị gãy
    public CheckoutServlet(ProductDAO productDAO, OrderDAO orderDAO) {
        this(productDAO, orderDAO, null);
    }

    // Constructor đầy đủ phục vụ unit test áp mã giảm giá với stub PromotionDAO
    public CheckoutServlet(ProductDAO productDAO, OrderDAO orderDAO, PromotionDAO promotionDAO) {
        this.productDAO = productDAO;
        this.orderDAO = orderDAO;
        this.promotionDAO = promotionDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return;
        }

        // Chế độ hiển thị màn hình xác nhận đặt hàng thành công sau PRG (có kiểm tra quyền sở hữu chống IDOR)
        if ("1".equals(request.getParameter("success"))) {
            handleConfirmationGet(request, response, currentUser);
            return;
        }

        Map<Integer, Integer> sessionCart = CartServlet.getSessionCartCopy(session);
        if (sessionCart.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/cart?error=empty");
            return;
        }

        String promoCodeParam = normalizePromoCodeParam(request.getParameter("promoCode"));
        String activePromoCode = !promoCodeParam.isEmpty()
                ? promoCodeParam
                : getSessionPromoCode(session);
        String activePaymentMethod = getSessionPaymentMethod(session);
        consumeFlashError(session, request);
        if (request.getAttribute("error") == null
                && "invalid_payment_method".equals(request.getParameter("error"))) {
            request.setAttribute("error", INVALID_PAYMENT_METHOD_MESSAGE);
        }

        try {
            CartServlet.CartHydrationResult hydrated = CartServlet.hydrateCartFromDatabase(sessionCart, productDAO);
            if (hydrated.modified) {
                CartServlet.syncCartSession(session, hydrated.cleanedCart);
            }
            if (hydrated.items.isEmpty()) {
                session.setAttribute(CartServlet.SESSION_FLASH_ERROR_KEY,
                        "Các sản phẩm trong giỏ hiện đã hết hàng hoặc ngừng kinh doanh.");
                response.sendRedirect(request.getContextPath() + "/cart?error=empty");
                return;
            }
            PromoResolution promoRes = resolvePromotionForPreview(activePromoCode, session, !promoCodeParam.isEmpty());
            populateCheckoutAttributes(request, hydrated, "", activePromoCode, activePaymentMethod, promoRes);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (doGet)", e);
            populateFallbackAttributes(request, "", activePromoCode, activePaymentMethod,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải trang đặt hàng, vui lòng thử lại sau.");
        }

        request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return;
        }

        Map<Integer, Integer> sessionCart = CartServlet.getSessionCartCopy(session);
        if (sessionCart.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/cart?error=empty");
            return;
        }

        String action = trimParam(request.getParameter("action"));
        String rawAddress = request.getParameter("shippingAddress");
        String trimmedAddress = (rawAddress != null) ? rawAddress.trim() : "";
        String rawPaymentMethod = trimParam(request.getParameter("paymentMethod"));

        // 1. Thao tác áp mã giảm giá (preview tính tiền phía server, giữ nguyên địa chỉ & phương thức thanh toán đã chọn)
        if ("apply_promo".equals(action)) {
            String preservedPayment = resolvePreservedPaymentMethod(rawPaymentMethod, session);
            handleApplyPromo(request, response, session, sessionCart, trimmedAddress, preservedPayment);
            return;
        }

        // 2. Thao tác gỡ mã giảm giá đang áp dụng (giữ nguyên địa chỉ & phương thức thanh toán đã chọn)
        if ("remove_promo".equals(action)) {
            if (session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
            }
            String preservedPayment = resolvePreservedPaymentMethod(rawPaymentMethod, session);
            forwardWithPromoFeedback(request, response, session, sessionCart, trimmedAddress,
                    "", preservedPayment, PromoResolution.empty(), "Đã gỡ mã giảm giá.", null);
            return;
        }

        // 3. Validate paymentMethod theo whitelist chặt (COD / BANK_TRANSFER), bỏ qua hoàn toàn paymentStatus giả mạo từ client
        String selectedPaymentMethod;
        if (rawPaymentMethod.isEmpty()) {
            selectedPaymentMethod = Order.PAYMENT_METHOD_COD;
        } else {
            selectedPaymentMethod = OrderDAO.normalizeValidPaymentMethod(rawPaymentMethod);
            if (selectedPaymentMethod == null) {
                if (session != null) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY, INVALID_PAYMENT_METHOD_MESSAGE);
                }
                response.sendRedirect(request.getContextPath() + "/checkout?error=invalid_payment_method");
                return;
            }
        }
        if (session != null) {
            session.setAttribute(SESSION_PAYMENT_METHOD_KEY, selectedPaymentMethod);
        }

        // 4. Thao tác đặt hàng chính thức: chỉ đọc địa chỉ + voucher + paymentMethod; không tin giá hay paymentStatus từ client
        String promoCodeParam = normalizePromoCodeParam(request.getParameter("promoCode"));
        String effectivePromoCode = !promoCodeParam.isEmpty()
                ? promoCodeParam
                : getSessionPromoCode(session);

        String validationError = validateShippingAddress(trimmedAddress);
        if (validationError != null) {
            forwardWithError(request, response, session, sessionCart, trimmedAddress,
                    effectivePromoCode, selectedPaymentMethod, validationError);
            return;
        }

        try {
            int orderId;
            if (Order.PAYMENT_METHOD_COD.equals(selectedPaymentMethod)) {
                if (effectivePromoCode.isEmpty()) {
                    // Giữ gọi overload 3 tham số khi COD + không mã để tương thích 100% unit test cũ
                    orderId = orderDAO.placeOrder(currentUser.getUserId(), trimmedAddress, sessionCart);
                } else {
                    orderId = orderDAO.placeOrder(currentUser.getUserId(), trimmedAddress, sessionCart, effectivePromoCode);
                }
            } else {
                orderId = orderDAO.placeOrder(
                        currentUser.getUserId(), trimmedAddress, sessionCart,
                        effectivePromoCode.isEmpty() ? null : effectivePromoCode,
                        selectedPaymentMethod);
            }

            if (orderId <= 0) {
                forwardWithError(request, response, session, sessionCart, trimmedAddress,
                        effectivePromoCode, selectedPaymentMethod,
                        "Không thể tạo đơn hàng lúc này, vui lòng thử lại.");
                return;
            }

            CartServlet.clearCartSession(session);
            if (session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
                session.removeAttribute(SESSION_PAYMENT_METHOD_KEY);
            }
            if (Order.PAYMENT_METHOD_BANK_TRANSFER.equals(selectedPaymentMethod)) {
                response.sendRedirect(request.getContextPath() + "/orders?id=" + orderId + "&message=placed_bank_transfer");
            } else {
                response.sendRedirect(request.getContextPath() + "/checkout?success=1&orderId=" + orderId);
            }
        } catch (OrderDAO.OrderBusinessException e) {
            forwardWithError(request, response, session, sessionCart, trimmedAddress,
                    effectivePromoCode, selectedPaymentMethod, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (doPost)", e);
            forwardWithError(request, response, session, sessionCart, trimmedAddress,
                    effectivePromoCode, selectedPaymentMethod,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi tạo đơn hàng, vui lòng thử lại sau.");
        }
    }

    private void handleApplyPromo(HttpServletRequest request,
                                  HttpServletResponse response,
                                  HttpSession session,
                                  Map<Integer, Integer> sessionCart,
                                  String trimmedAddress,
                                  String paymentMethod) throws ServletException, IOException {
        String code = normalizePromoCodeParam(request.getParameter("promoCode"));
        if (code.isEmpty()) {
            if (session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
            }
            forwardWithPromoFeedback(request, response, session, sessionCart, trimmedAddress,
                    "", paymentMethod, PromoResolution.empty(), null, "Vui lòng nhập mã giảm giá trước khi áp dụng.");
            return;
        }

        try {
            PromoResolution res = resolvePromotionForPreview(code, session, true);
            if (res.appliedPromo != null) {
                if (session != null) {
                    session.setAttribute(SESSION_PROMO_CODE_KEY, res.appliedPromo.getCode());
                }
                forwardWithPromoFeedback(request, response, session, sessionCart, trimmedAddress,
                        res.appliedPromo.getCode(), paymentMethod, res,
                        "Đã áp dụng mã giảm giá \"" + res.appliedPromo.getCode() + "\" thành công.", null);
            } else {
                if (session != null) {
                    session.removeAttribute(SESSION_PROMO_CODE_KEY);
                }
                forwardWithPromoFeedback(request, response, session, sessionCart, trimmedAddress,
                        code, paymentMethod, res, null, res.errorMessage);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (apply_promo)", e);
            forwardWithPromoFeedback(request, response, session, sessionCart, trimmedAddress,
                    code, paymentMethod, PromoResolution.empty(), null,
                    "Không thể kiểm tra mã giảm giá lúc này, vui lòng thử lại sau.");
        }
    }

    private void handleConfirmationGet(HttpServletRequest request,
                                       HttpServletResponse response,
                                       User currentUser) throws ServletException, IOException {
        Integer orderId = parsePositiveInt(request.getParameter("orderId"));
        if (orderId == null) {
            response.sendRedirect(request.getContextPath() + "/cart?error=order_not_found");
            return;
        }

        try {
            Order confirmed = orderDAO.findByIdAndUserId(orderId, currentUser.getUserId());
            if (confirmed == null) {
                // Chống IDOR: không phải đơn của người dùng hiện tại -> không lộ thông tin đơn
                response.sendRedirect(request.getContextPath() + "/cart?error=order_not_found");
                return;
            }
            request.setAttribute("orderConfirmed", confirmed);
            request.setAttribute("orderCreatedDateFormatted",
                    confirmed.getCreatedDate() != null ? confirmed.getCreatedDate().format(ORDER_DATE_FORMAT) : "");
            request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (confirmation)", e);
            populateFallbackAttributes(request, "", "", Order.PAYMENT_METHOD_COD,
                    "Không thể tải thông tin xác nhận đơn hàng lúc này, vui lòng thử lại sau.");
            request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
        }
    }

    private void forwardWithPromoFeedback(HttpServletRequest request,
                                          HttpServletResponse response,
                                          HttpSession session,
                                          Map<Integer, Integer> sessionCart,
                                          String shippingAddress,
                                          String promoCodeInput,
                                          String paymentMethod,
                                          PromoResolution promoRes,
                                          String promoSuccess,
                                          String promoError) throws ServletException, IOException {
        try {
            CartServlet.CartHydrationResult hydrated = CartServlet.hydrateCartFromDatabase(sessionCart, productDAO);
            if (hydrated.modified) {
                CartServlet.syncCartSession(session, hydrated.cleanedCart);
            }
            populateCheckoutAttributes(request, hydrated, shippingAddress, promoCodeInput, paymentMethod, promoRes);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Khong the tai lai tom tat gio hang khi ap ma voucher", ex);
            populateFallbackAttributes(request, shippingAddress, promoCodeInput, paymentMethod,
                    "Hệ thống đang bận khi cập nhật giỏ hàng, vui lòng thử lại.");
        }
        if (promoSuccess != null) {
            request.setAttribute("promoSuccess", promoSuccess);
        }
        if (promoError != null) {
            request.setAttribute("promoError", promoError);
        }
        request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
    }

    private void forwardWithError(HttpServletRequest request,
                                  HttpServletResponse response,
                                  HttpSession session,
                                  Map<Integer, Integer> sessionCart,
                                  String shippingAddress,
                                  String promoCodeInput,
                                  String paymentMethod,
                                  String errorMessage) throws ServletException, IOException {
        try {
            CartServlet.CartHydrationResult hydrated = CartServlet.hydrateCartFromDatabase(sessionCart, productDAO);
            if (hydrated.modified) {
                CartServlet.syncCartSession(session, hydrated.cleanedCart);
            }
            PromoResolution promoRes = resolvePromotionForPreview(promoCodeInput, session, false);
            populateCheckoutAttributes(request, hydrated, shippingAddress, promoCodeInput, paymentMethod, promoRes);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Khong the tai lai tom tat gio hang sau loi checkout", ex);
            populateFallbackAttributes(request, shippingAddress, promoCodeInput, paymentMethod, errorMessage);
        }
        request.setAttribute("error", errorMessage);
        request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
    }

    private PromoResolution resolvePromotionForPreview(String code, HttpSession session, boolean explicitRequest) {
        if (code == null || code.isEmpty() || promotionDAO == null) {
            return PromoResolution.empty();
        }
        Promotion promo = promotionDAO.findByCode(code);
        if (promo == null) {
            if (!explicitRequest && session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
            }
            return PromoResolution.error("Mã giảm giá \"" + code + "\" không tồn tại.");
        }
        LocalDate today = LocalDate.now();
        if (promo.getStartDate() != null && today.isBefore(promo.getStartDate())) {
            if (!explicitRequest && session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
            }
            return PromoResolution.error("Mã giảm giá \"" + promo.getCode() + "\" chưa đến thời gian áp dụng.");
        }
        if (promo.getEndDate() != null && today.isAfter(promo.getEndDate())) {
            if (!explicitRequest && session != null) {
                session.removeAttribute(SESSION_PROMO_CODE_KEY);
            }
            return PromoResolution.error("Mã giảm giá \"" + promo.getCode() + "\" đã hết hạn sử dụng.");
        }
        return PromoResolution.valid(promo);
    }

    private void populateCheckoutAttributes(HttpServletRequest request,
                                            CartServlet.CartHydrationResult hydrated,
                                            String shippingAddress,
                                            String promoCodeInput,
                                            String paymentMethod,
                                            PromoResolution promoRes) {
        BigDecimal subtotal = hydrated.subtotal != null ? hydrated.subtotal : BigDecimal.ZERO;
        Promotion applied = (promoRes != null) ? promoRes.appliedPromo : null;
        BigDecimal discountAmount = (applied != null) ? applied.calculateDiscount(subtotal) : BigDecimal.ZERO;
        BigDecimal finalTotal = (applied != null) ? applied.calculateFinalAmount(subtotal) : subtotal;

        request.setAttribute("cartItems", hydrated.items);
        request.setAttribute("cartWarnings", hydrated.warnings);
        request.setAttribute("cartSubtotal", subtotal);
        request.setAttribute("discountAmount", discountAmount);
        request.setAttribute("cartFinalTotal", finalTotal);
        request.setAttribute("cartTotalItems", hydrated.totalItems);
        request.setAttribute("requiresApproval", finalTotal.compareTo(Order.APPROVAL_THRESHOLD) >= 0);
        request.setAttribute("shippingAddress", shippingAddress);
        request.setAttribute("promoCode", applied != null ? applied.getCode() : promoCodeInput);
        request.setAttribute("appliedPromo", applied);
        request.setAttribute("paymentMethod",
                OrderDAO.normalizeValidPaymentMethod(paymentMethod) != null ? paymentMethod : Order.PAYMENT_METHOD_COD);
        if (promoRes != null && promoRes.errorMessage != null && request.getAttribute("promoError") == null) {
            request.setAttribute("promoError", promoRes.errorMessage);
        }
        request.setAttribute("activePromotions", loadActivePromotionsSafe());
    }

    private void populateFallbackAttributes(HttpServletRequest request,
                                            String shippingAddress,
                                            String promoCodeInput,
                                            String paymentMethod,
                                            String errorMessage) {
        request.setAttribute("cartItems", Collections.emptyList());
        request.setAttribute("cartWarnings", Collections.emptyList());
        request.setAttribute("cartSubtotal", BigDecimal.ZERO);
        request.setAttribute("discountAmount", BigDecimal.ZERO);
        request.setAttribute("cartFinalTotal", BigDecimal.ZERO);
        request.setAttribute("cartTotalItems", 0);
        request.setAttribute("requiresApproval", false);
        request.setAttribute("shippingAddress", shippingAddress);
        request.setAttribute("promoCode", promoCodeInput);
        request.setAttribute("appliedPromo", null);
        request.setAttribute("paymentMethod",
                OrderDAO.normalizeValidPaymentMethod(paymentMethod) != null ? paymentMethod : Order.PAYMENT_METHOD_COD);
        request.setAttribute("activePromotions", Collections.emptyList());
        request.setAttribute("error", errorMessage);
    }

    private String resolvePreservedPaymentMethod(String rawPaymentMethod, HttpSession session) {
        String normalized = OrderDAO.normalizeValidPaymentMethod(rawPaymentMethod);
        if (normalized != null) {
            if (session != null) {
                session.setAttribute(SESSION_PAYMENT_METHOD_KEY, normalized);
            }
            return normalized;
        }
        return getSessionPaymentMethod(session);
    }

    private String getSessionPaymentMethod(HttpSession session) {
        if (session == null) {
            return Order.PAYMENT_METHOD_COD;
        }
        Object stored = session.getAttribute(SESSION_PAYMENT_METHOD_KEY);
        if (stored instanceof String s) {
            String normalized = OrderDAO.normalizeValidPaymentMethod(s);
            if (normalized != null) {
                return normalized;
            }
        }
        return Order.PAYMENT_METHOD_COD;
    }

    private void consumeFlashError(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object flash = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (flash != null) {
            request.setAttribute("error", flash.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
    }

    private List<Promotion> loadActivePromotionsSafe() {
        if (promotionDAO == null) {
            return Collections.emptyList();
        }
        try {
            List<Promotion> active = promotionDAO.findActivePromotions();
            return active != null ? active : Collections.emptyList();
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Khong the tai danh sach voucher goi y", e);
            return Collections.emptyList();
        }
    }

    private String getSessionPromoCode(HttpSession session) {
        if (session == null) {
            return "";
        }
        Object stored = session.getAttribute(SESSION_PROMO_CODE_KEY);
        return (stored instanceof String s) ? normalizePromoCodeParam(s) : "";
    }

    private String normalizePromoCodeParam(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        return trimmed.length() > PromotionDAO.MAX_CODE_LENGTH
                ? trimmed.substring(0, PromotionDAO.MAX_CODE_LENGTH)
                : trimmed;
    }

    private String validateShippingAddress(String trimmedAddress) {
        if (trimmedAddress.isEmpty()) {
            return "Vui lòng nhập địa chỉ giao hàng.";
        }
        if (trimmedAddress.length() < MIN_ADDRESS_LENGTH) {
            return "Địa chỉ giao hàng phải có ít nhất " + MIN_ADDRESS_LENGTH + " ký tự.";
        }
        if (trimmedAddress.length() > MAX_ADDRESS_LENGTH) {
            return "Địa chỉ giao hàng không được vượt quá " + MAX_ADDRESS_LENGTH + " ký tự.";
        }
        return null;
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }

    private static final class PromoResolution {
        final Promotion appliedPromo;
        final String errorMessage;

        private PromoResolution(Promotion appliedPromo, String errorMessage) {
            this.appliedPromo = appliedPromo;
            this.errorMessage = errorMessage;
        }

        static PromoResolution empty() {
            return new PromoResolution(null, null);
        }

        static PromoResolution valid(Promotion promo) {
            return new PromoResolution(promo, null);
        }

        static PromoResolution error(String msg) {
            return new PromoResolution(null, msg);
        }
    }
}
