package com.coretech.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

// Entity ánh xạ chính xác bảng Promotions trong database QLBHDTnew
@Entity
@Table(name = "Promotions")
public class Promotion implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_PERCENT = "PERCENT";
    public static final String TYPE_AMOUNT = "AMOUNT";

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_UPCOMING = "UPCOMING";
    public static final String STATUS_EXPIRED = "EXPIRED";

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "promo_id")
    private int promoId;

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "discount_type", nullable = false, length = 10)
    private String discountType = TYPE_PERCENT;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 0)
    private BigDecimal discountValue = BigDecimal.ZERO;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    // Số lượng đơn hàng đang tham chiếu mã khuyến mãi (nạp sẵn trong PromotionDAO)
    @Transient
    private int orderCount;

    public Promotion() {
    }

    public Promotion(int promoId, String code, String discountType, BigDecimal discountValue,
                     LocalDate startDate, LocalDate endDate) {
        this.promoId = promoId;
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    // Kiểm tra mã khuyến mãi còn hiệu lực vào ngày chỉ định hay không
    public boolean isActiveOn(LocalDate date) {
        if (date == null || startDate == null || endDate == null) {
            return false;
        }
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    // Xác định trạng thái hiệu lực theo ngày hiện tại: ACTIVE / UPCOMING / EXPIRED
    public String getValidityStatus() {
        return getValidityStatusOn(LocalDate.now());
    }

    public String getValidityStatusOn(LocalDate today) {
        if (today == null || startDate == null || endDate == null) {
            return STATUS_EXPIRED;
        }
        if (today.isBefore(startDate)) {
            return STATUS_UPCOMING;
        }
        if (today.isAfter(endDate)) {
            return STATUS_EXPIRED;
        }
        return STATUS_ACTIVE;
    }

    // Tính số tiền giảm giá bằng BigDecimal (không vượt quá tạm tính, không bao giờ âm)
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        return calculateDiscount(this.discountType, this.discountValue, subtotal);
    }

    // Tính tổng thanh toán cuối sau khi trừ giảm giá (luôn >= 0)
    public BigDecimal calculateFinalAmount(BigDecimal subtotal) {
        return calculateFinalAmount(this.discountType, this.discountValue, subtotal);
    }

    // Hàm dùng chung tính số tiền giảm cho cả Checkout, OrderDAO và hiển thị đơn hàng
    public static BigDecimal calculateDiscount(String discountType, BigDecimal discountValue, BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0
                || discountValue == null || discountValue.compareTo(BigDecimal.ZERO) <= 0
                || discountType == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal rawDiscount;
        if (TYPE_PERCENT.equalsIgnoreCase(discountType.trim())) {
            rawDiscount = subtotal.multiply(discountValue).divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP);
        } else if (TYPE_AMOUNT.equalsIgnoreCase(discountType.trim())) {
            rawDiscount = discountValue.setScale(0, RoundingMode.HALF_UP);
        } else {
            return BigDecimal.ZERO;
        }
        if (rawDiscount.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return rawDiscount.compareTo(subtotal) > 0 ? subtotal : rawDiscount;
    }

    // Hàm dùng chung tính tổng tiền cuối cùng sau giảm (không bao giờ âm)
    public static BigDecimal calculateFinalAmount(String discountType, BigDecimal discountValue, BigDecimal subtotal) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount = calculateDiscount(discountType, discountValue, subtotal);
        BigDecimal result = subtotal.subtract(discount);
        return result.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : result;
    }

    public int getPromoId() {
        return promoId;
    }

    public void setPromoId(int promoId) {
        this.promoId = promoId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getDiscountType() {
        return discountType;
    }

    public void setDiscountType(String discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(int orderCount) {
        this.orderCount = orderCount;
    }
}
