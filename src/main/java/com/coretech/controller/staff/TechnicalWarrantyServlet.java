package com.coretech.controller.staff;

import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
import com.coretech.filter.AuthFilter;
import jakarta.persistence.PersistenceException;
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

// Controller quản lý & xử lý yêu cầu bảo hành / đổi trả (/staff/technical — RBAC: ADMIN & TECHNICAL)
@WebServlet("/staff/technical")
public class TechnicalWarrantyServlet extends HttpServlet {

    public static final String SESSION_FLASH_ERROR_KEY = "technicalWarrantyFlashError";
    public static final String SESSION_FLASH_SUCCESS_KEY = "technicalWarrantyFlashSuccess";

    private static final String TECHNICAL_VIEW = "/WEB-INF/views/staff/technical.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final int PAGE_SIZE = 10;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final DateTimeFormatter REQUEST_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(TechnicalWarrantyServlet.class.getName());

    // Các trạng thái đích hợp lệ cho thao tác chuyển trạng thái (khớp CHECK constraint QLBHDTnew)
    private static final Set<String> VALID_TARGET_STATUSES = Set.of(
            WarrantyRequest.STATUS_PROCESSING,
            WarrantyRequest.STATUS_DONE,
            WarrantyRequest.STATUS_RETURNED,
            WarrantyRequest.STATUS_REJECTED
    );

    private final WarrantyDAO warrantyDAO;

    public TechnicalWarrantyServlet() {
        this(new WarrantyDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị với stub DAO
    TechnicalWarrantyServlet(WarrantyDAO warrantyDAO) {
        this.warrantyDAO = warrantyDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireTechnicalOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlashMessages(session, request);

        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        String filterStatus = normalizeFilterStatus(request.getParameter("status"));
        String rawRequestTypeParam = request.getParameter("requestType");
        boolean isAdmin = AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName());
        String filterRequestType;
        if (rawRequestTypeParam == null && !isAdmin) {
            filterRequestType = WarrantyRequest.TYPE_WARRANTY;
        } else {
            filterRequestType = normalizeFilterRequestType(rawRequestTypeParam);
        }
        int currentPage = parsePage(request.getParameter("page"));

        request.setAttribute("isAdmin", isAdmin);
        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterStatus", filterStatus);
        request.setAttribute("filterRequestType", filterRequestType);
        request.setAttribute("pageSize", PAGE_SIZE);

        Map<Integer, String> requestDates = new HashMap<>();
        WarrantyRequest selectedRequest = null;
        String selectedRequestDate = "";

        try {
            Map<String, Long> summary = warrantyDAO.countSummary();
            long totalItems = warrantyDAO.countFiltered(keyword, filterStatus, filterRequestType);
            int totalPages;
            List<WarrantyRequest> requests;
            if (totalItems == 0) {
                totalPages = 0;
                currentPage = 1;
                requests = Collections.emptyList();
            } else {
                totalPages = (int) Math.ceil((double) totalItems / PAGE_SIZE);
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                requests = warrantyDAO.findFiltered(keyword, filterStatus, filterRequestType, currentPage, PAGE_SIZE);
                if (requests != null) {
                    for (WarrantyRequest reqItem : requests) {
                        requestDates.put(reqItem.getRequestId(), formatDate(reqItem));
                    }
                }
            }

            String idParam = trimParam(request.getParameter("id"));
            if (!idParam.isEmpty()) {
                Integer requestId = parsePositiveInt(idParam);
                if (requestId == null) {
                    if (request.getAttribute("error") == null) {
                        request.setAttribute("error", "Mã phiếu bảo hành/đổi trả cần xem không hợp lệ.");
                    }
                } else {
                    WarrantyRequest detail = warrantyDAO.findById(requestId);
                    if (detail == null) {
                        if (request.getAttribute("error") == null) {
                            request.setAttribute("error", "Không tìm thấy phiếu bảo hành/đổi trả #" + requestId + ".");
                        }
                    } else {
                        selectedRequest = detail;
                        selectedRequestDate = formatDate(detail);
                    }
                }
            }

            request.setAttribute("summary", summary != null ? summary : Collections.emptyMap());
            request.setAttribute("totalItems", totalItems);
            request.setAttribute("totalPages", totalPages);
            request.setAttribute("currentPage", currentPage);
            request.setAttribute("requests", requests != null ? requests : Collections.emptyList());
        } catch (WarrantyDAO.WarrantyBusinessException e) {
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", e.getMessage());
            }
            populateEmptyListDefaults(request);
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai TechnicalWarrantyServlet (doGet)", e);
            populateEmptyListDefaults(request);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi kết nối dữ liệu khi tải danh sách bảo hành.");
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai TechnicalWarrantyServlet (doGet)", e);
            populateEmptyListDefaults(request);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải danh sách bảo hành.");
            }
        }

        request.setAttribute("requestDates", requestDates);
        request.setAttribute("selectedRequest", selectedRequest);
        request.setAttribute("selectedRequestDate", selectedRequestDate);
        request.getRequestDispatcher(TECHNICAL_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User currentUser = requireTechnicalOrAdmin(request, response);
        if (currentUser == null) {
            return;
        }

        String ctx = request.getContextPath();
        HttpSession session = request.getSession(true);

        Integer requestId = parsePositiveInt(request.getParameter("requestId"));
        if (requestId == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Mã phiếu bảo hành/đổi trả không hợp lệ.");
            response.sendRedirect(ctx + "/staff/technical?error=invalid_request");
            return;
        }

        String nextStatus = trimParam(request.getParameter("nextStatus")).toUpperCase(Locale.ROOT);
        if (!VALID_TARGET_STATUSES.contains(nextStatus)) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Trạng thái chuyển đổi không hợp lệ.");
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=invalid_status");
            return;
        }

        String resolutionNote = trimParam(request.getParameter("resolutionNote"));
        if (resolutionNote.length() > WarrantyDAO.MAX_NOTE_LENGTH) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Ghi chú xử lý không được vượt quá " + WarrantyDAO.MAX_NOTE_LENGTH + " ký tự.");
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=invalid_note");
            return;
        }

        boolean isAdmin = AuthFilter.ROLE_ADMIN.equals(currentUser.getRoleName());
        try {
            if (!isAdmin) {
                WarrantyRequest target = warrantyDAO.findById(requestId);
                if (target != null && !WarrantyRequest.TYPE_WARRANTY.equals(target.getRequestType())) {
                    session.setAttribute(SESSION_FLASH_ERROR_KEY,
                            "Nhân viên Kỹ thuật chỉ được xử lý phiếu Bảo hành (WARRANTY). Phiếu đổi trả/khiếu nại thuộc thẩm quyền Bán hàng hoặc Quản trị viên.");
                    response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=forbidden_type");
                    return;
                }
            }

            if (resolutionNote.isEmpty()) {
                warrantyDAO.updateStatus(requestId, nextStatus, currentUser.getUserId());
            } else {
                Set<String> allowedTypes = isAdmin
                        ? WarrantyDAO.VALID_REQUEST_TYPES
                        : Set.of(WarrantyRequest.TYPE_WARRANTY);
                warrantyDAO.updateStatus(requestId, nextStatus, currentUser.getUserId(), resolutionNote, allowedTypes);
            }
            session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                    "Đã cập nhật phiếu #" + requestId + " sang trạng thái " + formatStatusLabel(nextStatus) + ".");
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&message=updated");
        } catch (WarrantyDAO.WarrantyBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=business");
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai TechnicalWarrantyServlet (doPost)", e);
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=system_error");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai TechnicalWarrantyServlet (doPost)", e);
            response.sendRedirect(ctx + "/staff/technical?id=" + requestId + "&error=system_error");
        }
    }

    // Kiểm tra phòng thủ xác thực và phân quyền (chỉ ADMIN và TECHNICAL)
    private User requireTechnicalOrAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (currentUser == null) {
            response.sendRedirect(request.getContextPath() + "/login?error=login_required");
            return null;
        }
        String role = currentUser.getRoleName();
        if (!AuthFilter.ROLE_ADMIN.equals(role) && !AuthFilter.ROLE_TECHNICAL.equals(role)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher(FORBIDDEN_VIEW).forward(request, response);
            return null;
        }
        return currentUser;
    }

    private void populateEmptyListDefaults(HttpServletRequest request) {
        request.setAttribute("summary", Collections.emptyMap());
        request.setAttribute("totalItems", 0L);
        request.setAttribute("totalPages", 0);
        request.setAttribute("currentPage", 1);
        request.setAttribute("requests", Collections.emptyList());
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
        Object flashSuccess = session.getAttribute(SESSION_FLASH_SUCCESS_KEY);
        if (flashSuccess != null) {
            request.setAttribute("successNotice", flashSuccess.toString());
            session.removeAttribute(SESSION_FLASH_SUCCESS_KEY);
        }
    }

    private String formatStatusLabel(String status) {
        if (WarrantyRequest.STATUS_PROCESSING.equals(status)) {
            return "Đang xử lý (PROCESSING)";
        }
        if (WarrantyRequest.STATUS_DONE.equals(status)) {
            return "Đã xử lý xong (DONE)";
        }
        if (WarrantyRequest.STATUS_RETURNED.equals(status)) {
            return "Đã bàn giao / đổi trả (RETURNED)";
        }
        if (WarrantyRequest.STATUS_REJECTED.equals(status)) {
            return "Từ chối (REJECTED)";
        }
        return status;
    }

    private String formatDate(WarrantyRequest req) {
        if (req == null || req.getCreatedDate() == null) {
            return "";
        }
        return req.getCreatedDate().format(REQUEST_DATE_FORMAT);
    }

    private String normalizeFilterStatus(String raw) {
        String upper = trimParam(raw).toUpperCase(Locale.ROOT);
        if (WarrantyDAO.STATUS_FILTER_CLOSED.equals(upper)) {
            return WarrantyDAO.STATUS_FILTER_CLOSED;
        }
        return WarrantyDAO.VALID_STATUSES.contains(upper) ? upper : "";
    }

    private String normalizeFilterRequestType(String raw) {
        String upper = trimParam(raw).toUpperCase(Locale.ROOT);
        return WarrantyDAO.VALID_REQUEST_TYPES.contains(upper) ? upper : "";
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
