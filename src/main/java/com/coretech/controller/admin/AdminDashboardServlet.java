package com.coretech.controller.admin;

import com.coretech.dao.DashboardReportDAO;
import com.coretech.entity.Order;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet({"/admin", "/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {

    private static final String DASHBOARD_VIEW = "/WEB-INF/views/admin/dashboard.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DISPLAY_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Logger LOGGER = Logger.getLogger(AdminDashboardServlet.class.getName());

    private final DashboardReportDAO reportDAO;

    public AdminDashboardServlet() {
        this(new DashboardReportDAO());
    }

    AdminDashboardServlet(DashboardReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) {
            return;
        }

        String rawRange = trimParam(request.getParameter("range")).toLowerCase(Locale.ROOT);
        String rawFrom = trimParam(request.getParameter("fromDate"));
        String rawTo = trimParam(request.getParameter("toDate"));

        LocalDate today = LocalDate.now();
        LocalDate fromDate = null;
        LocalDate toDate = null;
        String activeRange = "30d";
        String dateNotice = null;
        String dateError = null;

        boolean hasCustomInput = !rawFrom.isEmpty() || !rawTo.isEmpty();
        if (hasCustomInput) {
            LocalDate parsedFrom = parseIsoDate(rawFrom);
            LocalDate parsedTo = parseIsoDate(rawTo);
            if ((!rawFrom.isEmpty() && parsedFrom == null) || (!rawTo.isEmpty() && parsedTo == null)) {
                dateNotice = "Định dạng ngày lọc không hợp lệ (cần yyyy-MM-dd), hệ thống tạm áp dụng mặc định 30 ngày gần nhất.";
                fromDate = today.minusDays(29);
                toDate = today;
                activeRange = "30d";
            } else if (parsedFrom != null && parsedTo != null && parsedFrom.isAfter(parsedTo)) {
                dateError = "Ngày bắt đầu không được lớn hơn ngày kết thúc. Hệ thống tạm hiển thị 30 ngày gần nhất.";
                fromDate = today.minusDays(29);
                toDate = today;
                activeRange = "30d";
            } else {
                fromDate = parsedFrom;
                toDate = parsedTo;
                activeRange = "custom";
            }
        } else {
            if ("7d".equals(rawRange)) {
                activeRange = "7d";
                fromDate = today.minusDays(6);
                toDate = today;
            } else if ("all".equals(rawRange)) {
                activeRange = "all";
            } else {
                activeRange = "30d";
                fromDate = today.minusDays(29);
                toDate = today;
            }
        }

        String periodLabel = buildPeriodLabel(activeRange, fromDate, toDate);
        boolean exportCsv = "csv".equalsIgnoreCase(trimParam(request.getParameter("export")));

        try {
            DashboardReportDAO.DashboardReport report = reportDAO.loadReport(fromDate, toDate);
            if (exportCsv) {
                response.setCharacterEncoding("UTF-8");
                response.setContentType("text/csv; charset=UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"coretech-revenue-report.csv\"");
                String csv = DashboardReportDAO.buildCsvReport(report, periodLabel);
                PrintWriter writer = response.getWriter();
                writer.write(csv);
                writer.flush();
                return;
            }

            Map<Integer, String> orderDates = new HashMap<>();
            for (Order o : report.getRecentOrders()) {
                if (o.getCreatedDate() != null) {
                    orderDates.put(o.getOrderId(), o.getCreatedDate().format(ORDER_DATE_FMT));
                }
            }

            request.setAttribute("report", report);
            request.setAttribute("orderDates", orderDates);
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai AdminDashboardServlet", e);
            request.setAttribute("report", new DashboardReportDAO.DashboardReport());
            request.setAttribute("orderDates", Map.of());
            dateError = "Hệ thống đang bận khi tải dữ liệu thống kê doanh thu.";
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai AdminDashboardServlet", e);
            request.setAttribute("report", new DashboardReportDAO.DashboardReport());
            request.setAttribute("orderDates", Map.of());
            dateError = "Hệ thống đang bận khi tải dữ liệu thống kê doanh thu.";
        }

        request.setAttribute("activeRange", activeRange);
        request.setAttribute("fromDateValue", fromDate != null ? fromDate.toString() : "");
        request.setAttribute("toDateValue", toDate != null ? toDate.toString() : "");
        request.setAttribute("periodLabel", periodLabel);
        request.setAttribute("dateNotice", dateNotice);
        request.setAttribute("error", dateError);
        request.getRequestDispatcher(DASHBOARD_VIEW).forward(request, response);
    }

    private User requireAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return null;
        }
        if (!AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
            return null;
        }
        return currentUser;
    }

    private String buildPeriodLabel(String activeRange, LocalDate fromDate, LocalDate toDate) {
        if ("all".equals(activeRange)) {
            return "Toàn bộ thời gian";
        }
        String fromStr = fromDate != null ? fromDate.format(DISPLAY_DATE_FMT) : "Từ trước";
        String toStr = toDate != null ? toDate.format(DISPLAY_DATE_FMT) : "Hiện tại";
        return fromStr + " — " + toStr;
    }

    private LocalDate parseIsoDate(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String trimParam(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
