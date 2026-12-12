package com.coretech.controller.staff;

import com.coretech.dao.OrderDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

// Controller quản lý, xử lý đơn hàng và phê duyệt đơn lớn (/staff/sales/orders — RBAC: ADMIN & SALES)
@WebServlet("/staff/sales/orders")
public class SalesOrderServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR_KEY = "salesOrderFlashError";

    private static final String ORDERS_VIEW = "/WEB-INF/views/staff/orders.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final DateTimeFormatter ORDER_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(SalesOrderServlet.class.getName());

    private static final List<String> FILTER_STATUSES = List.of(
            Order.STATUS_PENDING_APPROVAL,
            Order.STATUS_PENDING,
            Order.STATUS_CONFIRMED,
            Order.STATUS_SHIPPING,
            Order.STATUS_COMPLETED,
            Order.STATUS_CANCELLED
    );

    private static final Set<String> ADVANCE_TARGET_STATUSES = Set.of(
            Order.STATUS_CONFIRMED,
            Order.STATUS_SHIPPING,
            Order.STATUS_COMPLETED
    );

    private final OrderDAO orderDAO;

    public SalesOrderServlet() {
        this(new OrderDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub DAO
    SalesOrderServlet(OrderDAO orderDAO) {
        this.orderDAO = orderDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireSalesOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlashError(session, request);

        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        String filterStatus = normalizeFilterStatus(request.getParameter("status"));
        String filterPaymentMethod = normalizeFilterPaymentMethod(request.getParameter("paymentMethod"));
        String filterPaymentStatus = normalizeFilterPaymentStatus(request.getParameter("paymentStatus"));
        int currentPage = parsePage(request.getParameter("page"));

        boolean isAdmin = AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName());
        request.setAttribute("isAdmin", isAdmin);
        request.setAttribute("filterStatuses", FILTER_STATUSES);
        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterStatus", filterStatus);
        request.setAttribute("filterPaymentMethod", filterPaymentMethod);
        request.setAttribute("filterPaymentStatus", filterPaymentStatus);
        request.setAttribute("pageSize", PAGE_SIZE);

        Map<Integer, String> orderDates = new HashMap<>();
        Order selectedOrder = null;
        String selectedOrderDate = "";

        try {
            boolean hasPaymentFilter = !filterPaymentMethod.isEmpty() || !filterPaymentStatus.isEmpty();
            Map<String, Long> statusCounts = orderDAO.countByStatus();
            long totalItems = hasPaymentFilter
                    ? orderDAO.countAllFiltered(keyword, filterStatus, filterPaymentMethod, filterPaymentStatus)
                    : orderDAO.countAllFiltered(keyword, filterStatus);
            int totalPages;
            List<Order> orders;
            if (totalItems == 0) {
                totalPages = 0;
                currentPage = 1;
                orders = Collections.emptyList();
            } else {
                totalPages = (int) Math.ceil((double) totalItems / PAGE_SIZE);
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                orders = hasPaymentFilter
                        ? orderDAO.findAllFiltered(keyword, filterStatus, filterPaymentMethod, filterPaymentStatus, currentPage, PAGE_SIZE)
                        : orderDAO.findAllFiltered(keyword, filterStatus, currentPage, PAGE_SIZE);
                for (Order ord : orders) {
                    orderDates.put(ord.getOrderId(), formatOrderDate(ord));
                }
            }

            String idParam = trimParam(request.getParameter("id"));
            if (!idParam.isEmpty()) {
                Integer orderId = parsePositiveInt(idParam);
                if (orderId == null) {
                    if (request.getAttribute("error") == null) {
                        request.setAttribute("error", "Mã đơn hàng cần xem không hợp lệ.");
                    }
                } else {
                    Order detail = orderDAO.findByIdForStaff(orderId);
                    if (detail == null) {
                        if (request.getAttribute("error") == null) {
                            request.setAttribute("error", "Không tìm thấy đơn hàng #" + orderId + ".");
                        }
                    } else {
                        selectedOrder = detail;
                        selectedOrderDate = formatOrderDate(detail);
                    }
                }
            }

            request.setAttribute("statusCounts", statusCounts != null ? statusCounts : Collections.emptyMap());
            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("orders", orders != null ? orders : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai SalesOrderServlet (doGet)", e);
            request.setAttribute("statusCounts", Collections.emptyMap());
            request.setAttribute("totalItems", 0L);
            request.setAttribute("totalPages", 0);
            request.setAttribute("currentPage", 1);
            request.setAttribute("orders", Collections.emptyList());
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải danh sách đơn hàng.");
            }
        }

        request.setAttribute("orderDates", orderDates);
        request.setAttribute("selectedOrder", selectedOrder);
        request.setAttribute("selectedOrderDate", selectedOrderDate);
        request.getRequestDispatcher(ORDERS_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireSalesOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        String ctx = request.getContextPath();
        HttpSession session = request.getSession(true);
        boolean isAdmin = AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName());
        String action = trimParam(request.getParameter("action")).toLowerCase(Locale.ROOT);
        Integer orderId = parsePositiveInt(request.getParameter("orderId"));

        if (orderId == null) {
            response.sendRedirect(ctx + "/staff/sales/orders?error=invalid_order");
            return;
        }

        try {
            if ("approve".equals(action)) {
                // Chặn cứng ở Servlet: chỉ ADMIN được duyệt đơn lớn PENDING_APPROVAL
                if (!isAdmin) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Chỉ Quản trị viên (ADMIN) mới có quyền phê duyệt đơn hàng lớn.");
                    response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&error=forbidden_approval");
                    return;
                }
                orderDAO.updateOrderStatus(orderId, Order.STATUS_CONFIRMED, currentUser.getUserId(), true);
                response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&message=approved");
            } else if ("advance".equals(action) || "update_status".equals(action)) {
                String nextStatus = trimParam(request.getParameter("nextStatus")).toUpperCase(Locale.ROOT);
                if (!ADVANCE_TARGET_STATUSES.contains(nextStatus)) {
                    response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&error=invalid_status");
                    return;
                }
                orderDAO.updateOrderStatus(orderId, nextStatus, currentUser.getUserId(), isAdmin);
                response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&message=updated");
            } else if ("confirm_payment".equals(action)) {
                // Lấy staffId trực tiếp từ sessionScope.currentUser, tuyệt đối không nhận từ form
                orderDAO.confirmPayment(orderId, currentUser.getUserId());
                response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&message=payment_confirmed");
            } else if ("cancel".equals(action)) {
                orderDAO.updateOrderStatus(orderId, Order.STATUS_CANCELLED, currentUser.getUserId(), isAdmin);
                response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&message=cancelled");
            } else {
                response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&error=invalid_action");
            }
        } catch (OrderDAO.OrderBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
            response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&error=business");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai SalesOrderServlet (doPost: " + action + ")", e);
            response.sendRedirect(ctx + "/staff/sales/orders?id=" + orderId + "&error=system_error");
        }
    }

    // Kiểm tra phòng thủ xác thực và phân quyền (chỉ ADMIN và SALES)
    private User requireSalesOrAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return null;
        }
        String role = currentUser.getRoleName();
        if (!AuthFilter.ROLE_ADMIN.equals(role) && !AuthFilter.ROLE_SALES.equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
            return null;
        }
        return currentUser;
    }

    private void consumeFlashError(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object flashErr = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (flashErr != null) {
            request.setAttribute("error", flashErr.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
    }

    private String formatOrderDate(Order order) {
        if (order == null || order.getCreatedDate() == null) {
            return "";
        }
        return order.getCreatedDate().format(ORDER_DATE_FORMAT);
    }

    private String normalizeFilterStatus(String raw) {
        String upper = trimParam(raw).toUpperCase(Locale.ROOT);
        return OrderDAO.VALID_STATUSES.contains(upper) ? upper : "";
    }

    private String normalizeFilterPaymentMethod(String raw) {
        String normalized = OrderDAO.normalizeValidPaymentMethod(raw);
        return normalized != null ? normalized : "";
    }

    private String normalizeFilterPaymentStatus(String raw) {
        String normalized = OrderDAO.normalizeValidPaymentStatus(raw);
        return normalized != null ? normalized : "";
    }

    private Integer parsePositiveInt(String raw) {
        String trimmed = trimParam(raw);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(trimmed);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int parsePage(String raw) {
        Integer parsed = parsePositiveInt(raw);
        return parsed != null ? parsed : 1;
    }

    private String trimParam(String value) {
        return value == null ? "" : value.trim();
    }
}
