package com.coretech.controller;

import com.coretech.dao.WarrantyDAO;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.User;
import com.coretech.entity.WarrantyRequest;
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
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/warranty-requests")
public class CustomerWarrantyServlet extends HttpServlet {

    public static final String SESSION_FLASH_SUCCESS_KEY = "customerWarrantyFlashSuccess";
    public static final String SESSION_FLASH_ERROR_KEY = "customerWarrantyFlashError";

    private static final String VIEW = "/WEB-INF/views/client/warranty-requests.jsp";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(CustomerWarrantyServlet.class.getName());

    private final WarrantyDAO warrantyDAO;

    public CustomerWarrantyServlet() {
        this(new WarrantyDAO());
    }

    CustomerWarrantyServlet(WarrantyDAO warrantyDAO) {
        this.warrantyDAO = warrantyDAO;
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

        consumeFlashMessages(session, request);

        List<WarrantyRequest> myRequests = Collections.emptyList();
        Map<Integer, String> requestDates = new HashMap<>();
        OrderDetail eligibleOrderDetail = null;

        Integer orderId = parsePositiveInt(request.getParameter("orderId"));
        Integer productId = parsePositiveInt(request.getParameter("productId"));

        try {
            List<WarrantyRequest> loaded = warrantyDAO.findByCustomerId(currentUser.getUserId());
            myRequests = (loaded != null) ? loaded : Collections.emptyList();
            for (WarrantyRequest reqItem : myRequests) {
                if (reqItem.getCreatedDate() != null) {
                    requestDates.put(reqItem.getRequestId(), reqItem.getCreatedDate().format(DATE_FORMAT));
                }
            }

            if (orderId != null && productId != null) {
                eligibleOrderDetail = warrantyDAO.findEligibleCompletedOrderDetail(
                        currentUser.getUserId(), orderId, productId);
                if (eligibleOrderDetail == null && request.getAttribute("error") == null) {
                    request.setAttribute("error",
                            "Chỉ có thể gửi yêu cầu bảo hành/đổi trả cho sản phẩm thuộc đơn hàng đã hoàn thành (COMPLETED) của chính bạn.");
                }
            }
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai CustomerWarrantyServlet (doGet)", e);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận khi tải danh sách bảo hành/đổi trả.");
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai CustomerWarrantyServlet (doGet)", e);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận khi tải danh sách bảo hành/đổi trả.");
            }
        }

        request.setAttribute("requests", myRequests);
        request.setAttribute("requestDates", requestDates);
        request.setAttribute("eligibleItem", eligibleOrderDetail);
        request.setAttribute("selectedOrderId", orderId);
        request.setAttribute("selectedProductId", productId);
        request.getRequestDispatcher(VIEW).forward(request, response);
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
        Integer orderId = parsePositiveInt(request.getParameter("orderId"));
        Integer productId = parsePositiveInt(request.getParameter("productId"));
        String requestType = WarrantyDAO.normalizeValidRequestType(request.getParameter("requestType"));
        String reason = request.getParameter("reason") != null ? request.getParameter("reason").trim() : "";

        if (orderId == null || productId == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Thông tin đơn hàng hoặc sản phẩm không hợp lệ.");
            response.sendRedirect(ctx + "/warranty-requests");
            return;
        }

        String retryUrl = ctx + "/warranty-requests?orderId=" + orderId + "&productId=" + productId;
        if (requestType == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Vui lòng chọn loại yêu cầu hợp lệ (Bảo hành, Đổi trả cơ bản hoặc Khiếu nại / Đổi trả phức tạp).");
            response.sendRedirect(retryUrl);
            return;
        }
        if (reason.isEmpty()) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Vui lòng mô tả chi tiết lý do bảo hành hoặc đổi trả.");
            response.sendRedirect(retryUrl);
            return;
        }
        if (reason.length() > WarrantyDAO.MAX_DESCRIPTION_LENGTH) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Mô tả lý do không được vượt quá " + WarrantyDAO.MAX_DESCRIPTION_LENGTH + " ký tự.");
            response.sendRedirect(retryUrl);
            return;
        }

        try {
            int requestId = warrantyDAO.createRequest(
                    currentUser.getUserId(), orderId, productId, requestType, reason);
            session.setAttribute(SESSION_FLASH_SUCCESS_KEY,
                    "Đã gửi yêu cầu #" + requestId + " thành công! Bộ phận phụ trách CoreTech sẽ sớm tiếp nhận và phản hồi.");
            response.sendRedirect(ctx + "/warranty-requests");
        } catch (WarrantyDAO.WarrantyBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
            response.sendRedirect(retryUrl);
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai CustomerWarrantyServlet (doPost)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi gửi yêu cầu, vui lòng thử lại sau.");
            response.sendRedirect(retryUrl);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai CustomerWarrantyServlet (doPost)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi gửi yêu cầu, vui lòng thử lại sau.");
            response.sendRedirect(retryUrl);
        }
    }

    private void consumeFlashMessages(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object err = session.getAttribute(SESSION_FLASH_ERROR_KEY);
        if (err != null) {
            request.setAttribute("error", err.toString());
            session.removeAttribute(SESSION_FLASH_ERROR_KEY);
        }
        Object ok = session.getAttribute(SESSION_FLASH_SUCCESS_KEY);
        if (ok != null) {
            request.setAttribute("successNotice", ok.toString());
            session.removeAttribute(SESSION_FLASH_SUCCESS_KEY);
        }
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
