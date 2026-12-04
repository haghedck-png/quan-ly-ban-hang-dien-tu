package com.coretech.controller;

import com.coretech.dao.ProductDAO;
import com.coretech.dao.ReviewDAO;
import com.coretech.entity.Product;
import com.coretech.entity.Review;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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

            List<Product> relatedProducts = productDAO.findRelatedPublicProducts(
                    product.getCategoryId(), productId, RELATED_LIMIT);

            request.setAttribute("notFound", false);
            request.setAttribute("product", product);
            request.setAttribute("reviews", safeReviews);
            request.setAttribute("reviewCount", safeReviews.size());
            request.setAttribute("averageRating", averageRating);
            request.setAttribute("reviewDates", reviewDates);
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
            request.setAttribute("relatedProducts", Collections.emptyList());
            request.setAttribute("error", SYSTEM_ERROR_MESSAGE);
        }

        request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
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
