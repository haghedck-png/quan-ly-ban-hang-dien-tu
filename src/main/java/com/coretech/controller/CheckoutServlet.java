package com.coretech.controller;

import com.coretech.dao.OrderDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller đặt hàng (/checkout): bắt buộc đăng nhập, luôn lấy giá thật từ DB, giao dịch nguyên tử và chống IDOR
@WebServlet("/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final String CHECKOUT_VIEW = "/WEB-INF/views/client/checkout.jsp";
    private static final int MIN_ADDRESS_LENGTH = 5;
    private static final int MAX_ADDRESS_LENGTH = 255;
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(CheckoutServlet.class.getName());

    private final ProductDAO productDAO;
    private final OrderDAO orderDAO;

    public CheckoutServlet() {
        this(new ProductDAO(), new OrderDAO());
    }

    public CheckoutServlet(ProductDAO productDAO, OrderDAO orderDAO) {
        this.productDAO = productDAO;
        this.orderDAO = orderDAO;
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
            populateCheckoutAttributes(request, hydrated, "");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (doGet)", e);
            populateFallbackAttributes(request, "",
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

        // Chỉ đọc địa chỉ giao hàng từ form; tuyệt đối không tin giá, tổng tiền, userId hay status từ client
        String rawAddress = request.getParameter("shippingAddress");
        String trimmedAddress = (rawAddress != null) ? rawAddress.trim() : "";

        String validationError = validateShippingAddress(trimmedAddress);
        if (validationError != null) {
            forwardWithError(request, response, session, sessionCart, trimmedAddress, validationError);
            return;
        }

        try {
            int orderId = orderDAO.placeOrder(currentUser.getUserId(), trimmedAddress, sessionCart);
            if (orderId <= 0) {
                forwardWithError(request, response, session, sessionCart, trimmedAddress,
                        "Không thể tạo đơn hàng lúc này, vui lòng thử lại.");
                return;
            }

            CartServlet.clearCartSession(session);
            response.sendRedirect(request.getContextPath() + "/checkout?success=1&orderId=" + orderId);
        } catch (OrderDAO.OrderBusinessException e) {
            forwardWithError(request, response, session, sessionCart, trimmedAddress, e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai CheckoutServlet (doPost)", e);
            forwardWithError(request, response, session, sessionCart, trimmedAddress,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi tạo đơn hàng, vui lòng thử lại sau.");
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
            populateFallbackAttributes(request, "",
                    "Không thể tải thông tin xác nhận đơn hàng lúc này, vui lòng thử lại sau.");
            request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
        }
    }

    private void forwardWithError(HttpServletRequest request,
                                  HttpServletResponse response,
                                  HttpSession session,
                                  Map<Integer, Integer> sessionCart,
                                  String shippingAddress,
                                  String errorMessage) throws ServletException, IOException {
        try {
            CartServlet.CartHydrationResult hydrated = CartServlet.hydrateCartFromDatabase(sessionCart, productDAO);
            if (hydrated.modified) {
                CartServlet.syncCartSession(session, hydrated.cleanedCart);
            }
            populateCheckoutAttributes(request, hydrated, shippingAddress);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Khong the tai lai tom tat gio hang sau loi checkout", ex);
            populateFallbackAttributes(request, shippingAddress, errorMessage);
        }
        request.setAttribute("error", errorMessage);
        request.getRequestDispatcher(CHECKOUT_VIEW).forward(request, response);
    }

    private void populateCheckoutAttributes(HttpServletRequest request,
                                            CartServlet.CartHydrationResult hydrated,
                                            String shippingAddress) {
        request.setAttribute("cartItems", hydrated.items);
        request.setAttribute("cartWarnings", hydrated.warnings);
        request.setAttribute("cartSubtotal", hydrated.subtotal);
        request.setAttribute("cartTotalItems", hydrated.totalItems);
        request.setAttribute("requiresApproval", hydrated.subtotal.compareTo(Order.APPROVAL_THRESHOLD) >= 0);
        request.setAttribute("shippingAddress", shippingAddress);
    }

    private void populateFallbackAttributes(HttpServletRequest request,
                                            String shippingAddress,
                                            String errorMessage) {
        request.setAttribute("cartItems", Collections.emptyList());
        request.setAttribute("cartWarnings", Collections.emptyList());
        request.setAttribute("cartSubtotal", BigDecimal.ZERO);
        request.setAttribute("cartTotalItems", 0);
        request.setAttribute("requiresApproval", false);
        request.setAttribute("shippingAddress", shippingAddress);
        request.setAttribute("error", errorMessage);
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
}
