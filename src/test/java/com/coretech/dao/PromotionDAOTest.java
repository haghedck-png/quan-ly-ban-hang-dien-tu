package com.coretech.dao;

import com.coretech.entity.Promotion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Kiểm thử tích hợp PromotionDAO trực tiếp trên QLBHDTnew (dọn sạch mã tạm trong finally)
class PromotionDAOTest {

    private final PromotionDAO promotionDAO = new PromotionDAO();

    @Test
    void docMaMauVaTinhGiamGia_dungPhanTramTienCoDinhVaChongAm() {
        List<Promotion> all = promotionDAO.findFiltered("", "all");
        assertTrue(all.size() >= 3, "Phải có ít nhất 3 mã mẫu trong QLBHDTnew");

        // WELCOME10 đang hoạt động trong năm 2026
        Promotion welcome = promotionDAO.findValidByCode("welcome10");
        assertNotNull(welcome);
        assertEquals("WELCOME10", welcome.getCode());
        assertEquals(Promotion.TYPE_PERCENT, welcome.getDiscountType());
        assertEquals(0, new BigDecimal("200000").compareTo(welcome.calculateDiscount(new BigDecimal("2000000"))));
        assertEquals(0, new BigDecimal("1800000").compareTo(welcome.calculateFinalAmount(new BigDecimal("2000000"))));

        // GIAM500K: giảm cố định lớn hơn tạm tính -> tổng thanh toán = 0 (không âm)
        Promotion giam500k = promotionDAO.findValidByCode("GIAM500K");
        assertNotNull(giam500k);
        assertEquals(Promotion.TYPE_AMOUNT, giam500k.getDiscountType());
        assertEquals(0, new BigDecimal("300000").compareTo(giam500k.calculateDiscount(new BigDecimal("300000"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(giam500k.calculateFinalAmount(new BigDecimal("300000"))));

        // TET2026 đã hết hạn (2026-01-15 -> 2026-02-15) -> findValidByCode trả null
        assertNotNull(promotionDAO.findByCode("TET2026"));
        assertNull(promotionDAO.findValidByCode("TET2026"));
    }

    @Test
    void crudVoucherVaRangBuocNghiepVu_trungCodeNgaySaiPhanTramLonHon100VaChanXoaDaGanDon() {
        String tempCode = "TEST_KM_" + (System.currentTimeMillis() % 100000);
        int createdId = -1;
        LocalDate today = LocalDate.now();

        try {
            // 1. Validate chặn phần trăm > 100
            Promotion overPercent = new Promotion(0, tempCode, Promotion.TYPE_PERCENT,
                    new BigDecimal("120"), today, today.plusDays(5));
            assertThrows(PromotionDAO.PromotionBusinessException.class, () -> promotionDAO.insert(overPercent));

            // 2. Validate chặn endDate < startDate
            Promotion badDates = new Promotion(0, tempCode, Promotion.TYPE_AMOUNT,
                    new BigDecimal("100000"), today.plusDays(5), today);
            assertThrows(PromotionDAO.PromotionBusinessException.class, () -> promotionDAO.insert(badDates));

            // 3. Tạo mới thành công (tự chuẩn hóa chữ hoa)
            Promotion valid = new Promotion(0, "  " + tempCode.toLowerCase() + "  ", Promotion.TYPE_AMOUNT,
                    new BigDecimal("150000"), today, today.plusDays(10));
            createdId = promotionDAO.insert(valid);
            assertTrue(createdId > 0);

            Promotion loaded = promotionDAO.findById(createdId);
            assertNotNull(loaded);
            assertEquals(tempCode, loaded.getCode());
            assertEquals(0, loaded.getOrderCount());

            // 4. Chặn trùng code
            Promotion dup = new Promotion(0, tempCode, Promotion.TYPE_PERCENT,
                    new BigDecimal("5"), today, today.plusDays(5));
            assertThrows(PromotionDAO.PromotionBusinessException.class, () -> promotionDAO.insert(dup));

            // 5. Cập nhật thành công
            loaded.setDiscountType(Promotion.TYPE_PERCENT);
            loaded.setDiscountValue(new BigDecimal("20"));
            assertTrue(promotionDAO.update(loaded));
            Promotion updated = promotionDAO.findById(createdId);
            assertEquals(Promotion.TYPE_PERCENT, updated.getDiscountType());
            assertEquals(0, new BigDecimal("20").compareTo(updated.getDiscountValue()));

            // 6. Chặn xóa voucher đã gắn đơn hàng (promo_id = 1, WELCOME10 đang gắn đơn #2)
            assertThrows(PromotionDAO.PromotionBusinessException.class, () -> promotionDAO.delete(1));

            // 7. Xóa thành công voucher tạm chưa gắn đơn
            assertTrue(promotionDAO.delete(createdId));
            assertNull(promotionDAO.findById(createdId));
            createdId = -1;
        } finally {
            if (createdId > 0) {
                try {
                    promotionDAO.delete(createdId);
                } catch (RuntimeException ignored) {
                    // Bỏ qua nếu đã xóa thành công
                }
            }
        }
    }
}
