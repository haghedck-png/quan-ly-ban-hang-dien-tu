package com.coretech.controller;

import com.coretech.dao.ReviewDAO;
import com.coretech.entity.User;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/reviews")
public class ReviewServlet extends HttpServlet {

    public static final String SESSION_FLASH_SUCCESS_KEY = "reviewFlashSuccess";
    public static final String SESSION_FLASH_ERROR_KEY = "reviewFlashError";

    private static final Logger LOGGER = Logger.getLogger(ReviewServlet.class.getName());

    private final ReviewDAO reviewDAO;

    public ReviewServlet() {
        this(new ReviewDAO());
    }

    ReviewServlet(ReviewDAO reviewDAO) {
        this.reviewDAO = reviewDAO;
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
        Integer productId = parsePositiveInt(request.getParameter("productId"));
        if (productId == null) {
            response.sendRedirect(ctx + "/products");
            return;
        }

        String redirectTarget = ctx + "/product-detail?id=" + productId + "#reviews";
        Integer rating = parseRating(request.getParameter("rating"));
        if (rating == null) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Vui lòng chọn số sao đánh giá hợp lệ (từ 1 đến 5 sao).");
            response.sendRedirect(redirectTarget);
            return;
        }

        String rawComment = request.getParameter("comment");
        String trimmedComment = (rawComment != null) ? rawComment.trim() : "";
        if (trimmedComment.isEmpty()) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, "Vui lòng nhập nội dung nhận xét sản phẩm.");
            response.sendRedirect(redirectTarget);
            return;
        }
        if (trimmedComment.length() > ReviewDAO.MAX_COMMENT_LENGTH) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Nội dung đánh giá không được vượt quá " + ReviewDAO.MAX_COMMENT_LENGTH + " ký tự.");
            response.sendRedirect(redirectTarget);
            return;
        }

        try {
            reviewDAO.createReview(currentUser.getUserId(), productId, rating, trimmedComment);
            session.setAttribute(SESSION_FLASH_SUCCESS_KEY, "Cảm ơn bạn đã gửi đánh giá cho sản phẩm!");
        } catch (ReviewDAO.ReviewBusinessException e) {
            session.setAttribute(SESSION_FLASH_ERROR_KEY, e.getMessage());
        } catch (PersistenceException e) {
            LOGGER.log(Level.SEVERE, "Loi JPA tai ReviewServlet (doPost)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi lưu đánh giá, vui lòng thử lại sau.");
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi he thong tai ReviewServlet (doPost)", e);
            session.setAttribute(SESSION_FLASH_ERROR_KEY,
                    "Hệ thống đang bận hoặc có lỗi dữ liệu khi lưu đánh giá, vui lòng thử lại sau.");
        }

        response.sendRedirect(redirectTarget);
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

    private Integer parseRating(String raw) {
        Integer val = parsePositiveInt(raw);
        if (val == null || val < 1 || val > 5) {
            return null;
        }
        return val;
    }
}
