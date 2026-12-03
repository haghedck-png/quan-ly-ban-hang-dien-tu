package com.coretech.dao;

import com.coretech.entity.Review;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;

import java.util.List;

// DAO đọc đánh giá sản phẩm từ bảng Reviews bằng JPA (chỉ đọc ở V1)
public class ReviewDAO {

    // Lấy danh sách đánh giá của sản phẩm sắp xếp mới nhất trước, điền sẵn reviewerName trước khi đóng EntityManager
    public List<Review> findByProductId(int productId) {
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
                review.setReviewerName(fullname);
                // Tách khỏi persistence context và bỏ tham chiếu User để tránh lộ thông tin tài khoản ra JSP
                em.detach(review);
                review.setUser(null);
            }
            return reviews;
        } finally {
            em.close();
        }
    }

    // Tính điểm đánh giá trung bình của sản phẩm (trả về 0.0 nếu chưa có đánh giá)
    public double getAverageRatingByProductId(int productId) {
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
}
