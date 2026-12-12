package com.coretech.controller;

import com.coretech.dao.OrderDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller quản lý lịch sử, xem chi tiết và khách tự hủy đơn hàng cá nhân (/orders, chống IDOR)
@WebServlet("/orders")
public class OrderHistoryServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR_KEY = "orderHistoryFlashError";

    private static final String ORDERS_VIEW = "/WEB-INF/views/client/orders.jsp";
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(OrderHistoryServlet.class.getName());

    private final OrderDAO orderDAO;

    public OrderHistoryServlet() {
        this(new OrderDAO());
    }

    public OrderHistoryServlet(OrderDAO orderDAO) {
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

        consumeFlashError(session, request);

        List<Order> orders = Collections.emptyList();
        Map<Integer, String> orderDates = new HashMap<>();
        Order selectedOrder = null;
        String selectedOrderDate = "";

        try {
            List<Order> loadedOrders = orderDAO.findByUserId(currentUser.getUserId());
            orders = (loadedOrders != null) ? loadedOrders : Collections.emptyList();
            for (Order order : orders) {
                if (order != null) {
                    orderDates.put(order.getOrderId(), formatOrderDate(order));
                }
            }

            String idParam = request.getParameter("id");
            if (idParam != null && !idParam.trim().isEmpty()) {
                Integer orderId = parsePositiveInt(idParam);
                if (orderId == null) {
                    request.setAttribute("error", "Không tìm thấy đơn hàng hoặc bạn không có quyền xem đơn này.");
                } else {
                    Order detail = orderDAO.findByIdAndUserId(orderId, currentUser.getUserId());
                    if (detail == null) {
                        request.setAttribute("error", "Không tìm thấy đơn hàng hoặc bạn không có quyền xem đơn này.");
                    } else {
                        if (detail.getItems() == null) {
                            detail.setItems(Collections.emptyList());
                        }
                        selectedOrder = detail;
                        selectedOrderDate = formatOrderDate(detail);
                    }
                }
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai OrderHistoryServlet (doGet)", e);
            request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải lịch sử đơn hàng, vui lòng thử lại sau.");
        }

        request.setAttribute("orders", orders);
        request.setAttribute("orderDates", orderDates);
        request.setAttribute("selectedOrder", selectedOrder);
        request.setAttribute("selectedOrderDate", selectedOrderDate);
        request.getRequestDispatcher(ORDERS_VIEW).forward(request, response);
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

        String ctx = request.getContextPath();
        String action = request.getParameter("action");
        String normalizedAction = (action != null) ? action.trim().toLowerCase() : "";
        if (!"cancel".equals(normalizedAction)) {
            response.sendRedirect(ctx + "/orders?error=invalid_action");
            return;
        }

        Integer orderId = parsePositiveInt(request.getParameter("orderId"));
        if (orderId == null) {
            response.sendRedirect(ctx + "/orders?error=invalid_order");
            return;
        }

        try {
            // Luôn lấy userId từ session, tuyệt đối không nhận từ request parameter
            boolean cancelled = orderDAO.cancelOrderByCustomer(orderId, currentUser.getUserId());
            if (cancelled) {
                response.sendRedirect(ctx + "/orders?id=" + orderId + "&message=cancelled");
            } else {
                response.sendRedirect(ctx + "/orders?error=cannot_cancel");
            }
        } catch (OrderDAO.OrderBusinessException e) {
            if (session != null) {
                session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
            }
            response.sendRedirect(ctx + "/orders?id=" + orderId + "&error=paid_cannot_cancel");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai OrderHistoryServlet (doPost cancel)", e);
            response.sendRedirect(ctx + "/orders?error=system_error");
        }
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

    private String formatOrderDate(Order order) {
        if (order == null || order.getCreatedDate() == null) {
            return "";
        }
        return order.getCreatedDate().format(ORDER_DATE_FORMAT);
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
