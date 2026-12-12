package com.coretech.controller;

import com.coretech.dao.ProductDAO;
import com.coretech.dao.ReviewDAO;
import com.coretech.entity.Product;
import com.coretech.entity.Review;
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

// Xử lý trang chi tiết sản phẩm công khai kèm đánh giá và sản phẩm liên quan (/product-detail)
@WebServlet("/product-detail")
public class ProductDetailServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ProductDetailServlet.class.getName());
    private static final int RELATED_LIMIT = 4;
    private static final DateTimeFormatter REVIEW_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String DETAIL_VIEW = "/WEB-INF/views/client/product-detail.jsp";
    private static final String NOT_FOUND_MESSAGE =
            "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh.";
    private static final String SYSTEM_ERROR_MESSAGE =
            "Hệ thống đang bận hoặc có lỗi dữ liệu, vui lòng thử lại sau.";

    private final ProductDAO productDAO;
    private final ReviewDAO reviewDAO;

    public ProductDetailServlet() {
        this(new ProductDAO(), new ReviewDAO());
    }

    // Constructor phục vụ kiểm thử đơn vị
    ProductDetailServlet(ProductDAO productDAO, ReviewDAO reviewDAO) {
        this.productDAO = productDAO;
        this.reviewDAO = reviewDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer productId = parsePositiveInt(request.getParameter("id"));
        if (productId == null) {
            markNotFound(request, response);
            request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        consumeReviewFlash(session, request);

        try {
            Product product = productDAO.findPublicById(productId);
            if (product == null) {
                markNotFound(request, response);
                request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
                return;
            }

            List<Review> reviews = reviewDAO.findByProductId(productId);
            List<Review> safeReviews = reviews != null ? reviews : Collections.emptyList();
            double averageRating = safeReviews.isEmpty() ? 0.0 : reviewDAO.getAverageRatingByProductId(productId);

            Map<Integer, String> reviewDates = new HashMap<>();
            for (Review review : safeReviews) {
                if (review.getCreatedDate() != null) {
                    reviewDates.put(review.getReviewId(), review.getCreatedDate().format(REVIEW_DATE_FORMAT));
                }
            }

            boolean hasPurchased = false;
            boolean hasReviewed = false;
            User currentUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
            if (currentUser != null && currentUser.getUserId() > 0) {
                hasPurchased = reviewDAO.hasCompletedPurchase(currentUser.getUserId(), productId);
                hasReviewed = reviewDAO.hasReviewed(currentUser.getUserId(), productId);
            }
            boolean canReview = (currentUser != null) && hasPurchased && !hasReviewed;

            List<Product> relatedProducts = productDAO.findRelatedPublicProducts(
                    product.getCategoryId(), productId, RELATED_LIMIT);

            request.setAttribute("notFound", false);
            request.setAttribute("product", product);
            request.setAttribute("reviews", safeReviews);
            request.setAttribute("reviewCount", safeReviews.size());
            request.setAttribute("averageRating", averageRating);
            request.setAttribute("reviewDates", reviewDates);
            request.setAttribute("hasPurchased", hasPurchased);
            request.setAttribute("hasReviewed", hasReviewed);
            request.setAttribute("canReview", canReview);
            request.setAttribute("relatedProducts",
                    relatedProducts != null ? relatedProducts : Collections.emptyList());
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Loi CSDL tai ProductDetailServlet", e);
            request.setAttribute("notFound", false);
            request.setAttribute("product", null);
            request.setAttribute("reviews", Collections.emptyList());
            request.setAttribute("reviewCount", 0);
            request.setAttribute("averageRating", 0.0);
            request.setAttribute("reviewDates", Collections.emptyMap());
            request.setAttribute("hasPurchased", false);
            request.setAttribute("hasReviewed", false);
            request.setAttribute("canReview", false);
            request.setAttribute("relatedProducts", Collections.emptyList());
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
        }

        request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
    }

    private void consumeReviewFlash(HttpSession session, HttpServletRequest request) {
        if (session == null) {
            return;
        }
        Object success = session.getAttribute(ReviewServlet.SESSION_FLASH_SUCCESS_KEY);
        if (success != null) {
            request.setAttribute("reviewSuccess", success.toString());
            session.removeAttribute(ReviewServlet.SESSION_FLASH_SUCCESS_KEY);
        }
        Object err = session.getAttribute(ReviewServlet.SESSION_FLASH_ERROR_KEY);
        if (err != null) {
            request.setAttribute("reviewError", err.toString());
            session.removeAttribute(ReviewServlet.SESSION_FLASH_ERROR_KEY);
        }
    }

    private void markNotFound(HttpServletRequest request, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        request.setAttribute("notFound", true);
        request.setAttribute("error", NOT_FOUND_MESSAGE);
    }

    private Integer parsePositiveInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
