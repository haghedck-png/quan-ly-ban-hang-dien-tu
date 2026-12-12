package com.coretech.controller.admin;

import com.coretech.dao.ReviewDAO;
import com.coretech.entity.Review;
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
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/admin/reviews")
public class AdminReviewServlet extends HttpServlet {

    public static final String SESSION_FLASH_SUCCESS_KEY = "adminReviewFlashSuccess";
    public static final String SESSION_FLASH_ERROR_KEY = "adminReviewFlashError";

    private static final String REVIEWS_VIEW = "/WEB-INF/views/admin/reviews.jsp";
    private static final String FORBIDDEN_VIEW = "/WEB-INF/views/common/403.jsp";
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final DateTimeFormatter REVIEW_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Logger LOGGER = Logger.getLogger(AdminReviewServlet.class.getName());

    private final ReviewDAO reviewDAO;

    public AdminReviewServlet() {
        this(new ReviewDAO());
    }

    AdminReviewServlet(ReviewDAO reviewDAO) {
        this.reviewDAO = reviewDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) {
            return;
        }

        HttpSession session = request.getSession(false);
        consumeFlashMessages(session, request);

        String keyword = trimParam(request.getParameter("keyword"));
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        Integer filterRating = parseRating(request.getParameter("rating"));

        request.setAttribute("filterKeyword", keyword);
        request.setAttribute("filterRating", filterRating != null ? String.valueOf(filterRating) : "");

        Map<Integer, String> reviewDates = new HashMap<>();
        try {
            List<Review> reviews = reviewDAO.findAllForAdmin(filterRating, keyword);
            List<Review> safeReviews = reviews != null ? reviews : Collections.emptyList();
            for (Review r : safeReviews) {
                if (r.getCreatedDate() != null) {
                    reviewDates.put(r.getReviewId(), r.getCreatedDate().format(REVIEW_DATE_FORMAT));
                }
            }
            request.setAttribute("reviews", safeReviews);
            request.setAttribute("totalReviews", safeReviews.size());
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai AdminReviewServlet (doGet)", e);
            request.setAttribute("reviews", Collections.emptyList());
            request.setAttribute("totalReviews", 0);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải danh sách đánh giá.");
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai AdminReviewServlet (doGet)", e);
            request.setAttribute("reviews", Collections.emptyList());
            request.setAttribute("totalReviews", 0);
            if (request.getAttribute("error") == null) {
                request.setAttribute("error", "Hệ thống đang bận hoặc có lỗi dữ liệu khi tải danh sách đánh giá.");
            }
        }

        request.setAttribute("reviewDates", reviewDates);
        request.getRequestDispatcher(REVIEWS_VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User admin = requireAdmin(request, response);
        if (admin == null) {
            return;
        }

        String ctx = request.getContextPath();
        HttpSession session = request.getSession(true);
        String action = trimParam(request.getParameter("action")).toLowerCase(Locale.ROOT);
        if (!"delete".equals(action)) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Thao tác yêu cầu không hợp lệ.");
            response.sendRedirect(ctx + "/admin/reviews");
            return;
        }

        Integer reviewId = parsePositiveInt(request.getParameter("reviewId"));
        if (reviewId == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Mã đánh giá không hợp lệ.");
            response.sendRedirect(ctx + "/admin/reviews");
            return;
        }

        try {
            boolean deleted = reviewDAO.deleteReview(reviewId);
            if (deleted) {
                session.setAttribute(SESSION_FLASH_SUCCESS_KEY, "Đã xóa đánh giá #" + reviewId + " thành công.");
            } else {
                session.setAttribute(SESSION_FLASH_ERROR_KEY, "Không tìm thấy đánh giá #" + reviewId + " để xóa.");
            }
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai AdminReviewServlet (doPost delete)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Có lỗi dữ liệu khi xóa đánh giá, vui lòng thử lại.");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai AdminReviewServlet (doPost delete)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Hệ thống đang bận khi xóa đánh giá, vui lòng thử lại.");
        }

        response.sendRedirect(ctx + "/admin/reviews");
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
        String trimmed = trimParam(raw);
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(trimmed);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseRating(String raw) {
        Integer val = parsePositiveInt(raw);
        return (val != null && val >= 1 && val <= 5) ? val : null;
    }

    private String trimParam(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
