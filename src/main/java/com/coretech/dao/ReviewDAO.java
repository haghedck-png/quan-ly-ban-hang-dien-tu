package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.Product;
import com.coretech.entity.Review;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ReviewDAO {

    public static final int MAX_COMMENT_LENGTH = 500;
    private static final int MAX_KEYWORD_LENGTH = 100;

    public static class ReviewBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public ReviewBusinessException(String message) {
            super(message);
        }
    }

    public List<Review> findByProductId(int productId) {
        if (productId <= 0) {
            return Collections.emptyList();
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Review> reviews = em.createQuery(
                            "SELECT r FROM Review r JOIN FETCH r.user "
                          + "WHERE r.productId = :productId "
                          + "ORDER BY r.createdDate DESC, r.reviewId DESC",
                            Review.class)
                    .setParameter("productId", productId)
                    .getResultList();
            for (Review review : reviews) {
                String fullname = (review.getUser() != null && review.getUser().getFullname() != null)
                        ? review.getUser().getFullname()
                        : "Khách hàng";
                String username = (review.getUser() != null) ? review.getUser().getUsername() : null;
                review.setReviewerName(fullname);
                review.setReviewerUsername(username);
                em.detach(review);
                review.setUser(null);
                review.setProduct(null);
            }
            return reviews;
        } finally {
            em.close();
        }
    }

    public double getAverageRatingByProductId(int productId) {
        if (productId <= 0) {
            return 0.0;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Double avg = em.createQuery(
                            "SELECT AVG(CAST(r.rating AS double)) FROM Review r WHERE r.productId = :productId",
                            Double.class)
                    .setParameter("productId", productId)
                    .getSingleResult();
            return avg != null ? avg : 0.0;
        } finally {
            em.close();
        }
    }

    public long countByProductId(int productId) {
        if (productId <= 0) {
            return 0L;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery(
                            "SELECT COUNT(r) FROM Review r WHERE r.productId = :productId",
                            Long.class)
                    .setParameter("productId", productId)
                    .getSingleResult();
            return cnt != null ? cnt : 0L;
        } finally {
            em.close();
        }
    }

    public boolean hasCompletedPurchase(int customerId, int productId) {
        if (customerId <= 0 || productId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return hasCompletedPurchase(em, customerId, productId);
        } finally {
            em.close();
        }
    }

    public boolean hasReviewed(int customerId, int productId) {
        if (customerId <= 0 || productId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return hasReviewed(em, customerId, productId);
        } finally {
            em.close();
        }
    }

    public int createReview(int customerId, int productId, int rating, String comment) {
        if (customerId <= 0) {
            throw new ReviewBusinessException("Tài khoản đánh giá không hợp lệ.");
        }
        if (productId <= 0) {
            throw new ReviewBusinessException("Sản phẩm đánh giá không hợp lệ.");
        }
        if (rating < 1 || rating > 5) {
            throw new ReviewBusinessException("Số sao đánh giá phải từ 1 đến 5.");
        }
        String trimmedComment = (comment != null) ? comment.trim() : "";
        if (trimmedComment.isEmpty()) {
            throw new ReviewBusinessException("Vui lòng nhập nội dung nhận xét sản phẩm.");
        }
        if (trimmedComment.length() > MAX_COMMENT_LENGTH) {
            throw new ReviewBusinessException("Nội dung đánh giá không được vượt quá " + MAX_COMMENT_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Product product = em.find(Product.class, productId);
            if (product == null) {
                tx.rollback();
                throw new ReviewBusinessException("Sản phẩm không tồn tại.");
            }
            em.detach(product);

            if (!hasCompletedPurchase(em, customerId, productId)) {
                tx.rollback();
                throw new ReviewBusinessException(
                        "Bạn chỉ có thể đánh giá sau khi đã hoàn tất mua sản phẩm này.");
            }
            if (hasReviewed(em, customerId, productId)) {
                tx.rollback();
                throw new ReviewBusinessException("Bạn đã gửi đánh giá cho sản phẩm này rồi.");
            }

            Review review = new Review();
            review.setUserId(customerId);
            review.setProductId(productId);
            review.setRating(rating);
            review.setComment(trimmedComment);
            review.setCreatedDate(LocalDateTime.now().withNano(0));

            em.persist(review);
            em.flush();
            int generatedId = review.getReviewId();

            tx.commit();
            return generatedId;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public List<Review> findAllForAdmin(Integer ratingFilter, String keyword) {
        Integer validRating = (ratingFilter != null && ratingFilter >= 1 && ratingFilter <= 5) ? ratingFilter : null;
        String trimmedKw = normalizeKeyword(keyword);

        StringBuilder jpql = new StringBuilder(
                "SELECT r FROM Review r JOIN FETCH r.user u JOIN FETCH r.product p WHERE 1 = 1");
        if (validRating != null) {
            jpql.append(" AND r.rating = :rating");
        }
        if (!trimmedKw.isEmpty()) {
            jpql.append(" AND (LOWER(p.productName) LIKE :kw ESCAPE '!' ")
                .append("OR LOWER(u.fullname) LIKE :kw ESCAPE '!' ")
                .append("OR LOWER(u.username) LIKE :kw ESCAPE '!' ")
                .append("OR LOWER(COALESCE(r.comment, '')) LIKE :kw ESCAPE '!')");
        }
        jpql.append(" ORDER BY r.createdDate DESC, r.reviewId DESC");

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Review> query = em.createQuery(jpql.toString(), Review.class);
            if (validRating != null) {
                query.setParameter("rating", validRating);
            }
            if (!trimmedKw.isEmpty()) {
                query.setParameter("kw", "%" + escapeLike(trimmedKw.toLowerCase(Locale.ROOT)) + "%");
            }

            List<Review> reviews = query.getResultList();
            for (Review review : reviews) {
                review.setReviewerName(
                        review.getUser() != null && review.getUser().getFullname() != null
                                ? review.getUser().getFullname()
                                : "Khách hàng");
                review.setReviewerUsername(review.getUser() != null ? review.getUser().getUsername() : null);
                review.setProductName(
                        review.getProduct() != null && review.getProduct().getProductName() != null
                                ? review.getProduct().getProductName()
                                : "Sản phẩm #" + review.getProductId());
                em.detach(review);
                review.setUser(null);
                review.setProduct(null);
            }
            return reviews;
        } finally {
            em.close();
        }
    }

    public boolean deleteReview(int reviewId) {
        if (reviewId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            int deleted = em.createQuery("DELETE FROM Review r WHERE r.reviewId = :id")
                    .setParameter("id", reviewId)
                    .executeUpdate();
            tx.commit();
            return deleted == 1;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    private boolean hasCompletedPurchase(EntityManager em, int customerId, int productId) {
        Long cnt = em.createQuery(
                        "SELECT COUNT(od) FROM OrderDetail od JOIN od.order o "
                      + "WHERE o.customerId = :customerId AND o.status = :completed AND od.productId = :productId",
                        Long.class)
                .setParameter("customerId", customerId)
                .setParameter("completed", Order.STATUS_COMPLETED)
                .setParameter("productId", productId)
                .getSingleResult();
        return cnt != null && cnt > 0;
    }

    private boolean hasReviewed(EntityManager em, int customerId, int productId) {
        Long cnt = em.createQuery(
                        "SELECT COUNT(r) FROM Review r WHERE r.userId = :customerId AND r.productId = :productId",
                        Long.class)
                .setParameter("customerId", customerId)
                .setParameter("productId", productId)
                .getSingleResult();
        return cnt != null && cnt > 0;
    }

    private String normalizeKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > MAX_KEYWORD_LENGTH ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                  .replace("%", "!%")
                  .replace("_", "!_");
    }
}
