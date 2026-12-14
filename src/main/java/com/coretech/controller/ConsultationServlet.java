package com.coretech.controller;

import com.coretech.dao.ConsultationDAO;
import com.coretech.entity.ConsultationRequest;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/consultations")
public class ConsultationServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR = "consultationFlashError";
    public static final String SESSION_FLASH_SUCCESS = "consultationFlashSuccess";
    public static final String SESSION_DRAFT_PURPOSE = "consultationDraftPurpose";
    public static final String SESSION_DRAFT_BUDGET = "consultationDraftBudget";
    public static final String SESSION_DRAFT_NOTE = "consultationDraftNote";

    private static final String VIEW_PATH = "/WEB-INF/views/client/consultations.jsp";
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(ConsultationServlet.class.getName());

    private final ConsultationDAO consultationDAO;

    public ConsultationServlet() {
        this(new ConsultationDAO());
    }

    ConsultationServlet(ConsultationDAO consultationDAO) {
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

        consumeFlash(session, request);
        request.setAttribute("purposes", ConsultationDAO.VALID_PURPOSES);

        List<ConsultationRequest> requests = Collections.emptyList();
        Map<Integer, String> createdDates = new HashMap<>();
        Map<Integer, String> updatedDates = new HashMap<>();

        try {
            List<ConsultationRequest> loaded = consultationDAO.findByCustomerId(currentUser.getUserId());
            requests = (loaded != null) ? loaded : Collections.emptyList();
            for (ConsultationRequest item : requests) {
                createdDates.put(item.getRequestId(),
                        item.getCreatedDate() != null ? item.getCreatedDate().format(DATE_TIME_FMT) : "—");
                updatedDates.put(item.getRequestId(),
                        item.getUpdatedDate() != null ? item.getUpdatedDate().format(DATE_TIME_FMT) : "");
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi tai danh sach tu van cau hinh PC cho khach hang", e);
            request.setAttribute("error", "Không thể tải danh sách yêu cầu tư vấn lúc này, vui lòng thử lại sau.");
        }

        request.setAttribute("consultationRequests", requests);
        request.setAttribute("createdDates", createdDates);
        request.setAttribute("updatedDates", updatedDates);
        request.getRequestDispatcher(VIEW_PATH).forward(request, response);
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

        String action = trimParam(request.getParameter("action"));
        if ("close".equals(action)) {
            handleClose(request, response, session, currentUser);
            return;
        }
        handleCreate(request, response, session, currentUser);
    }

    private void handleCreate(HttpServletRequest request, HttpServletResponse response,
                              HttpSession session, User currentUser) throws IOException {
        String purpose = trimParam(request.getParameter("purpose"));
        String rawBudget = trimParam(request.getParameter("budget"));
        String note = trimParam(request.getParameter("note"));

        BigDecimal budget = parseBudget(rawBudget);
        if (budget == null) {
            saveDraft(session, purpose, rawBudget, note);
            session.setAttribute(SESSION_FLASH_ERROR, "Ngân sách không hợp lệ. Vui lòng nhập số tiền từ 1.000.000 đến 500.000.000 ₫.");
            response.sendRedirect(request.getContextPath() + "/consultations");
            return;
        }

        try {
            int newId = consultationDAO.create(currentUser.getUserId(), purpose, budget, note);
            session.setAttribute(SESSION_FLASH_SUCCESS,
                    "Đã gửi yêu cầu tư vấn #" + newId + " thành công. Nhân viên bán hàng sẽ phản hồi cấu hình phù hợp cho bạn sớm nhất.");
            response.sendRedirect(request.getContextPath() + "/consultations?message=created");
        } catch (ConsultationDAO.ConsultationBusinessException e) {
            saveDraft(session, purpose, rawBudget, note);
            session.setAttribute(SESSION_FLASH_ERROR, e.getMessage());
            response.sendRedirect(request.getContextPath() + "/consultations");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi tao yeu cau tu van PC", e);
            saveDraft(session, purpose, rawBudget, note);
            session.setAttribute(SESSION_FLASH_ERROR, "Hệ thống đang bận, không thể gửi yêu cầu tư vấn lúc này.");
            response.sendRedirect(request.getContextPath() + "/consultations");
        }
    }

    private void handleClose(HttpServletRequest request, HttpServletResponse response,
                             HttpSession session, User currentUser) throws IOException {
        Integer requestId = parsePositiveInt(request.getParameter("requestId"));
        if (requestId == null) {
            session.setAttribute(SESSION_FLASH_ERROR, "Mã phiếu tư vấn không hợp lệ.");
            response.sendRedirect(request.getContextPath() + "/consultations");
            return;
        }
        try {
            consultationDAO.close(requestId, currentUser.getUserId(), false);
            session.setAttribute(SESSION_FLASH_SUCCESS, "Đã đóng yêu cầu tư vấn #" + requestId + ".");
            response.sendRedirect(request.getContextPath() + "/consultations?message=closed");
        } catch (ConsultationDAO.ConsultationBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR, e.getMessage());
            response.sendRedirect(request.getContextPath() + "/consultations");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi dong phieu tu van #" + requestId, e);
            session.setAttribute(SESSION_FLASH_ERROR, "Hệ thống đang bận, không thể đóng phiếu tư vấn lúc này.");
            response.sendRedirect(request.getContextPath() + "/consultations");
        }
    }

    static BigDecimal parseBudget(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String digits = raw.replaceAll("[\\s.,₫đVNDvnd]", "");
        if (!digits.matches("^\\d{1,12}$")) {
            return null;
        }
        try {
            return new BigDecimal(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void saveDraft(HttpSession session, String purpose, String budget, String note) {
        session.setAttribute(SESSION_DRAFT_PURPOSE, purpose);
        session.setAttribute(SESSION_DRAFT_BUDGET, budget);
        session.setAttribute(SESSION_DRAFT_NOTE, note);
    }

    private void consumeFlash(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        moveAttr(session, request, SESSION_FLASH_ERROR, "error");
        moveAttr(session, request, SESSION_FLASH_SUCCESS, "successNotice");
        moveAttr(session, request, SESSION_DRAFT_PURPOSE, "draftPurpose");
        moveAttr(session, request, SESSION_DRAFT_BUDGET, "draftBudget");
        moveAttr(session, request, SESSION_DRAFT_NOTE, "draftNote");
    }

    private void moveAttr(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object val = session.getAttribute(sessionKey);
        if (val != null) {
            request.setAttribute(reqKey, val);
            session.removeAttribute(sessionKey);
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
