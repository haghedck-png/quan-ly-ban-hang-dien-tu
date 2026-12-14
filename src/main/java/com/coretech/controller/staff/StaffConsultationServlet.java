package com.coretech.controller.staff;

import com.coretech.dao.ConsultationDAO;
import com.coretech.dao.ProductDAO;
import com.coretech.entity.ConsultationRequest;
import com.coretech.entity.Product;
import com.coretech.entity.User;
import com.coretech.filter.AuthFilter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/staff/consultations")
public class StaffConsultationServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR = "staffConsultationFlashError";
    public static final String SESSION_FLASH_SUCCESS = "staffConsultationFlashSuccess";

    private static final String VIEW_PATH = "/WEB-INF/views/staff/consultations.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int PRODUCT_PICKER_LIMIT = 200;
    private static final Logger LOGGER = Logger.getLogger(StaffConsultationServlet.class.getName());

    private final ConsultationDAO consultationDAO;
    private final ProductDAO productDAO;

    public StaffConsultationServlet() {
        this(new ConsultationDAO(), new ProductDAO());
    }

    StaffConsultationServlet(ConsultationDAO consultationDAO, ProductDAO productDAO) {
        this.consultationDAO = consultationDAO;
        this.productDAO = productDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireSalesOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlash(session, request);

        String statusFilter = ConsultationDAO.normalizeStatusFilter(request.getParameter("status"));
        request.setAttribute("filterStatus", statusFilter);

        List<ConsultationRequest> requests = Collections.emptyList();
        List<Product> availableProducts = Collections.emptyList();
        Map<String, Long> statusCounts = Collections.emptyMap();
        Map<Integer, String> createdDates = new HashMap<>();
        Map<Integer, String> updatedDates = new HashMap<>();

        try {
            statusCounts = consultationDAO.countByStatus();
            List<ConsultationRequest> loaded = consultationDAO.findAll(statusFilter);
            requests = (loaded != null) ? loaded : Collections.emptyList();
            for (ConsultationRequest item : requests) {
                createdDates.put(item.getRequestId(),
                        item.getCreatedDate() != null ? item.getCreatedDate().format(DATE_TIME_FMT) : "—");
                updatedDates.put(item.getRequestId(),
                        item.getUpdatedDate() != null ? item.getUpdatedDate().format(DATE_TIME_FMT) : "");
            }
            List<Product> products = productDAO.findFiltered("", null, "available", 1, PRODUCT_PICKER_LIMIT);
            availableProducts = (products != null) ? products : Collections.emptyList();
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi tai danh sach phieu tu van cau hinh PC cho nhan vien", e);
            request.setAttribute("error", "Không thể tải danh sách phiếu tư vấn lúc này, vui lòng thử lại sau.");
        }

        request.setAttribute("consultationRequests", requests);
        request.setAttribute("availableProducts", availableProducts);
        request.setAttribute("statusCounts", statusCounts);
        request.setAttribute("createdDates", createdDates);
        request.setAttribute("updatedDates", updatedDates);
        request.getRequestDispatcher(VIEW_PATH).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireSalesOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        String action = trimParam(request.getParameter("action"));
        String returnStatus = ConsultationDAO.normalizeStatusFilter(request.getParameter("returnStatus"));
        String redirectUrl = buildRedirectUrl(request.getContextPath(), returnStatus);

        Integer requestId = parsePositiveInt(request.getParameter("requestId"));
        if (requestId == null) {
            if (session != null) {
                session.setAttribute(SESSION_FLASH_ERROR, "Mã phiếu tư vấn không hợp lệ.");
            }
            response.sendRedirect(redirectUrl);
            return;
        }

        try {
            if ("reply".equals(action)) {
                String recommendation = request.getParameter("recommendation");
                consultationDAO.reply(requestId, currentUser.getUserId(), recommendation);
                if (session != null) {
                    session.setAttribute(SESSION_FLASH_SUCCESS,
                            "Đã gửi cấu hình tư vấn cho phiếu #" + requestId + ".");
                }
            } else if ("close".equals(action)) {
                consultationDAO.close(requestId, currentUser.getUserId(), true);
                if (session != null) {
                    session.setAttribute(SESSION_FLASH_SUCCESS,
                            "Đã đóng phiếu tư vấn #" + requestId + ".");
                }
            } else {
                if (session != null) {
                    session.setAttribute(SESSION_FLASH_ERROR, "Thao tác không hợp lệ.");
                }
            }
        } catch (ConsultationDAO.ConsultationBusinessException e) {
            if (session != null) {
                session.setAttribute(SESSION_FLASH_ERROR, e.getMessage());
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi xu ly phieu tu van #" + requestId + " action=" + action, e);
            if (session != null) {
                session.setAttribute(SESSION_FLASH_ERROR, "Hệ thống đang bận, không thể cập nhật phiếu tư vấn.");
            }
        }

        response.sendRedirect(redirectUrl);
    }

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

    private String buildRedirectUrl(String contextPath, String statusFilter) {
        if (!"ALL".equals(statusFilter)) {
            return contextPath + "/staff/consultations?status="
                    + URLEncoder.encode(statusFilter, StandardCharsets.UTF_8);
        }
        return contextPath + "/staff/consultations";
    }

    private void consumeFlash(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object err = session.getAttribute(SESSION_FLASH_ERROR);
        if (err != null) {
            request.setAttribute("error", err);
            session.removeAttribute(SESSION_FLASH_ERROR);
        }
        Object ok = session.getAttribute(SESSION_FLASH_SUCCESS);
        if (ok != null) {
            request.setAttribute("successNotice", ok);
            session.removeAttribute(SESSION_FLASH_SUCCESS);
        }
    }

    private String trimParam(String raw) {
        return raw != null ? raw.trim() : "";
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) {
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
