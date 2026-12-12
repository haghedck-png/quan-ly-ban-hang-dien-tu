package com.coretech.dao;

import com.coretech.entity.Review;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp ReviewDAO trực tiếp trên CSDL QLBHDTnew (chỉ đọc, không sửa dữ liệu mẫu)
class ReviewDAOTest {

    private final ReviewDAO reviewDAO = new ReviewDAO();

    @Test
    void findByProductIdVaAverageRating_traVeDungDuLieuMauVaDocDuocReviewerName() {
        // Sản phẩm ID 1 (iPhone 15 128GB): 1 đánh giá 5 sao của Nguyễn Văn An
        List<Review> r1 = reviewDAO.findByProductId(1);
        assertEquals(1, r1.size());
        assertEquals(5, r1.get(0).getRating());
        assertEquals("Nguyễn Văn An", r1.get(0).getReviewerName());
        assertNotNull(r1.get(0).getComment());
        assertNotNull(r1.get(0).getCreatedDate());
        assertNull(r1.get(0).getUser(), "Không giữ tham chiếu User sau khi đã điền reviewerName");
        assertEquals(5.0, reviewDAO.getAverageRatingByProductId(1), 0.001);

        // Sản phẩm ID 4 (Lenovo LOQ 15IRH8): 1 đánh giá 4 sao của Nguyễn Văn An
        List<Review> r4 = reviewDAO.findByProductId(4);
        assertEquals(1, r4.size());
        assertEquals(4, r4.get(0).getRating());
        assertEquals("Nguyễn Văn An", r4.get(0).getReviewerName());
        assertEquals(4.0, reviewDAO.getAverageRatingByProductId(4), 0.001);

        // Sản phẩm ID 10 (Bàn phím cơ Akko 3068): 1 đánh giá 5 sao của Trần Thị Bình
        List<Review> r10 = reviewDAO.findByProductId(10);
        assertEquals(1, r10.size());
        assertEquals(5, r10.get(0).getRating());
        assertEquals("Trần Thị Bình", r10.get(0).getReviewerName());
        assertEquals(5.0, reviewDAO.getAverageRatingByProductId(10), 0.001);
    }

    @Test
    void sanPhamChuaCoDanhGia_traVeDanhSachRongVaDiemTrungBinhKhong() {
        List<Review> empty = reviewDAO.findByProductId(11);
        assertNotNull(empty);
        assertTrue(empty.isEmpty());
        assertEquals(0.0, reviewDAO.getAverageRatingByProductId(11), 0.001);
    }

    @Test
    void createReviewVaDeleteReview_chanChuaMuaChanTrungChanRatingSaiVaAdminXoaDuoc() {
        // khach01 (user 5) đã mua COMPLETED sản phẩm 8 (SSD Samsung 980 500GB trong đơn #2) và chưa đánh giá
        assertTrue(reviewDAO.hasCompletedPurchase(5, 8));
        assertFalse(reviewDAO.hasReviewed(5, 8));
        // khach01 chưa mua sản phẩm 11 (Camera Imou)
        assertFalse(reviewDAO.hasCompletedPurchase(5, 11));

        // Chặn khách chưa mua
        assertThrows(ReviewDAO.ReviewBusinessException.class,
                () -> reviewDAO.createReview(5, 11, 5, "Chưa mua nhưng thử đánh giá"));

        // Chặn rating ngoài 1..5 và comment rỗng
        assertThrows(ReviewDAO.ReviewBusinessException.class,
                () -> reviewDAO.createReview(5, 8, 0, "Rating 0"));
        assertThrows(ReviewDAO.ReviewBusinessException.class,
                () -> reviewDAO.createReview(5, 8, 6, "Rating 6"));
        assertThrows(ReviewDAO.ReviewBusinessException.class,
                () -> reviewDAO.createReview(5, 8, 5, "   "));

        int createdId = -1;
        try {
            createdId = reviewDAO.createReview(5, 8, 5, "SSD chạy rất nhanh, đóng gói cẩn thận!");
            assertTrue(createdId > 0);
            assertTrue(reviewDAO.hasReviewed(5, 8));

            // Chặn đánh giá trùng cùng khách + cùng sản phẩm
            assertThrows(ReviewDAO.ReviewBusinessException.class,
                    () -> reviewDAO.createReview(5, 8, 4, "Thử đánh giá lần 2"));

            // Admin tìm kiếm theo rating & từ khóa thấy đánh giá vừa tạo
            int targetId = createdId;
            List<Review> adminList = reviewDAO.findAllForAdmin(5, "đóng gói cẩn thận");
            assertTrue(adminList.stream().anyMatch(r -> r.getReviewId() == targetId
                    && "SSD Samsung 980 500GB".equals(r.getProductName())
                    && "Nguyễn Văn An".equals(r.getReviewerName())));

            // Admin xóa đánh giá thành công
            assertTrue(reviewDAO.deleteReview(createdId));
            createdId = -1;
            assertFalse(reviewDAO.hasReviewed(5, 8));
        } finally {
            if (createdId > 0) {
                reviewDAO.deleteReview(createdId);
            }
        }
    }
}
