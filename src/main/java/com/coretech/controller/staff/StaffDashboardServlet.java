package com.coretech.controller.staff;

import com.coretech.dao.ConsultationDAO;
import com.coretech.dao.OrderDAO;
import com.coretech.dao.WarehouseDAO;
import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.ConsultationRequest;
import com.coretech.entity.Order;
import com.coretech.entity.Product;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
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
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet({"/staff", "/staff/dashboard"})
public class StaffDashboardServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(StaffDashboardServlet.class.getName());
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int URGENT_LIMIT = 6;

    private static final Set<String> ALLOWED_ROLES = Set.of("ADMIN", "SALES", "WAREHOUSE", "TECHNICAL");

    private final OrderDAO orderDAO;
    private final WarehouseDAO warehouseDAO;
    private final WarrantyDAO warrantyDAO;
    private final ConsultationDAO consultationDAO;

    public StaffDashboardServlet() {
        this(new OrderDAO(), new WarehouseDAO(), new WarrantyDAO(), new ConsultationDAO());
    }

    StaffDashboardServlet(OrderDAO orderDAO, WarehouseDAO warehouseDAO, WarrantyDAO warrantyDAO) {
        this(orderDAO, warehouseDAO, warrantyDAO, new ConsultationDAO());
    }

    StaffDashboardServlet(OrderDAO orderDAO, WarehouseDAO warehouseDAO,
                          WarrantyDAO warrantyDAO, ConsultationDAO consultationDAO) {
        this.orderDAO = orderDAO;
        this.warehouseDAO = warehouseDAO;
        this.warrantyDAO = warrantyDAO;
        this.consultationDAO = consultationDAO;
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
        String role = currentUser.getRoleName();
        if (role == null || !ALLOWED_ROLES.contains(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/common/403.jsp").forward(request, response);
            return;
        }

        try {
            if ("SALES".equals(role)) {
                loadSalesDashboard(request);
            } else if ("WAREHOUSE".equals(role)) {
                loadWarehouseDashboard(request);
            } else if ("TECHNICAL".equals(role)) {
                loadTechnicalDashboard(request);
            } else {
                loadAdminStaffDashboard(request);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Lỗi tải dữ liệu bảng điều khiển nhân viên cho vai trò " + role, e);
            request.setAttribute("dashboardError", "Không thể tải đầy đủ số liệu thống kê lúc này. Vui lòng thử lại sau.");
        }

        request.getRequestDispatcher("/WEB-INF/views/staff/dashboard.jsp").forward(request, response);
    }

    private void loadSalesDashboard(HttpServletRequest request) {
        Map<String, Long> orderCounts = orderDAO.countByStatus();
        long pendingOrders = getCount(orderCounts, Order.STATUS_PENDING);
        long bankUnpaidCount = orderDAO.countPendingBankReconciliation();
        long openReturnBasic = warrantyDAO.countOpenByType(WarrantyRequest.TYPE_RETURN_BASIC);
        long completedThisMonth = orderDAO.countCompletedThisMonth();
        Map<String, Long> consultCounts = consultationDAO.countByStatus();
        long pendingConsultations = getCount(consultCounts, ConsultationRequest.STATUS_PENDING);

        List<Order> urgentOrders = orderDAO.findUrgentOrdersForSales(URGENT_LIMIT);
        Map<Integer, String> orderDates = new HashMap<>();
        for (Order o : urgentOrders) {
            orderDates.put(o.getOrderId(),
                    o.getCreatedDate() != null ? o.getCreatedDate().format(DATE_TIME_FMT) : "—");
        }

        request.setAttribute("salesPendingCount", pendingOrders);
        request.setAttribute("salesBankUnpaidCount", bankUnpaidCount);
        request.setAttribute("salesOpenReturnBasicCount", openReturnBasic);
        request.setAttribute("salesCompletedMonthCount", completedThisMonth);
        request.setAttribute("salesPendingConsultationsCount", pendingConsultations);
        request.setAttribute("urgentSalesOrders", urgentOrders);
        request.setAttribute("urgentOrderDates", orderDates);
    }

    private void loadWarehouseDashboard(HttpServletRequest request) {
        Map<String, Long> invStats = warehouseDAO.getInventoryStats();
        Map<String, Long> orderCounts = orderDAO.countByStatus();

        long outOfStock = getCount(invStats, "outOfStockCount");
        long lowStock = getCount(invStats, "lowStockCount");
        long confirmedOrders = getCount(orderCounts, Order.STATUS_CONFIRMED);
        long totalProducts = getCount(invStats, "totalProducts");

        List<Product> urgentProducts = warehouseDAO.findLowOrOutOfStock(URGENT_LIMIT);

        request.setAttribute("whOutOfStockCount", outOfStock);
        request.setAttribute("whLowStockCount", lowStock);
        request.setAttribute("whAlertTotalCount", outOfStock + lowStock);
        request.setAttribute("whConfirmedOrdersCount", confirmedOrders);
        request.setAttribute("whTotalProductsCount", totalProducts);
        request.setAttribute("urgentWarehouseProducts", urgentProducts);
    }

    private void loadTechnicalDashboard(HttpServletRequest request) {
        Map<String, Long> summary = warrantyDAO.countSummaryByTypes(Set.of(WarrantyRequest.TYPE_WARRANTY));
        long received = getCount(summary, WarrantyRequest.STATUS_RECEIVED);
        long processing = getCount(summary, WarrantyRequest.STATUS_PROCESSING);
        long done = getCount(summary, WarrantyRequest.STATUS_DONE);
        long totalWarranty = getCount(summary, "ALL");
        long completedMonth = warrantyDAO.countCompletedWarrantyThisMonth();

        List<WarrantyRequest> urgentTickets = warrantyDAO.findOpenByType(WarrantyRequest.TYPE_WARRANTY, URGENT_LIMIT);
        Map<Integer, String> ticketDates = new HashMap<>();
        for (WarrantyRequest w : urgentTickets) {
            ticketDates.put(w.getRequestId(),
                    w.getCreatedDate() != null ? w.getCreatedDate().format(DATE_TIME_FMT) : "—");
        }

        request.setAttribute("techReceivedCount", received);
        request.setAttribute("techProcessingCount", processing);
        request.setAttribute("techOpenTotalCount", received + processing + done);
        request.setAttribute("techCompletedMonthCount", completedMonth);
        request.setAttribute("techTotalWarrantyCount", totalWarranty);
        request.setAttribute("urgentTechnicalTickets", urgentTickets);
        request.setAttribute("urgentTicketDates", ticketDates);
    }

    private void loadAdminStaffDashboard(HttpServletRequest request) {
        Map<String, Long> orderCounts = orderDAO.countByStatus();
        Map<String, Long> invStats = warehouseDAO.getInventoryStats();
        Map<String, Long> warrantySummary = warrantyDAO.countSummaryByTypes(Set.of(WarrantyRequest.TYPE_WARRANTY));

        long pendingOrders = getCount(orderCounts, Order.STATUS_PENDING);
        long pendingApproval = getCount(orderCounts, Order.STATUS_PENDING_APPROVAL);
        long bankUnpaidCount = orderDAO.countPendingBankReconciliation();
        long outOfStock = getCount(invStats, "outOfStockCount");
        long lowStock = getCount(invStats, "lowStockCount");
        long openReturnBasic = warrantyDAO.countOpenByType(WarrantyRequest.TYPE_RETURN_BASIC);
        long openReturnComplex = warrantyDAO.countOpenByType(WarrantyRequest.TYPE_RETURN_COMPLEX);
        long techOpen = getCount(warrantySummary, WarrantyRequest.STATUS_RECEIVED)
                + getCount(warrantySummary, WarrantyRequest.STATUS_PROCESSING)
                + getCount(warrantySummary, WarrantyRequest.STATUS_DONE);

        List<Order> urgentOrders = orderDAO.findUrgentOrdersForSales(URGENT_LIMIT);
        Map<Integer, String> orderDates = new HashMap<>();
        for (Order o : urgentOrders) {
            orderDates.put(o.getOrderId(),
                    o.getCreatedDate() != null ? o.getCreatedDate().format(DATE_TIME_FMT) : "—");
        }

        request.setAttribute("adminPendingOrdersCount", pendingOrders + pendingApproval);
        request.setAttribute("salesPendingCount", pendingOrders);
        request.setAttribute("salesBankUnpaidCount", bankUnpaidCount);
        request.setAttribute("adminOpenReturnsCount", openReturnBasic + openReturnComplex);
        request.setAttribute("whAlertTotalCount", outOfStock + lowStock);
        request.setAttribute("techOpenTotalCount", techOpen);
        request.setAttribute("urgentSalesOrders", urgentOrders);
        request.setAttribute("urgentOrderDates", orderDates);
    }

    private long getCount(Map<String, Long> map, String key) {
        if (map == null) {
            return 0L;
        }
        Long val = map.get(key);
        return val != null ? val : 0L;
    }
}
