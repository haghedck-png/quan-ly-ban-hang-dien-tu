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
}
