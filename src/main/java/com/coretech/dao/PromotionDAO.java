package com.coretech.dao;

import com.coretech.entity.Promotion;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

// DAO quản lý mã giảm giá / voucher (bảng Promotions) bằng 100% JPQL tham số hóa
public class PromotionDAO {

    public static final int MAX_CODE_LENGTH = 30;
    public static final int MAX_KEYWORD_LENGTH = 50;
    public static final BigDecimal MAX_PERCENT_VALUE = new BigDecimal("100");
    public static final BigDecimal MAX_AMOUNT_VALUE = new BigDecimal("999999999999");

    // Khớp chính xác CHECK constraint của bảng Promotions trong database/QLBHDTnew.sql
    public static final Set<String> VALID_DISCOUNT_TYPES = Set.of(
            Promotion.TYPE_PERCENT,
            Promotion.TYPE_AMOUNT
    );

    public static final Set<String> VALID_STATUS_FILTERS = Set.of(
            "all", "active", "upcoming", "expired"
    );

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{3,30}$");

    // Ngoại lệ nghiệp vụ voucher (trùng mã, sai định dạng, hết hạn, đang được gắn vào đơn hàng...)
    public static class PromotionBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public PromotionBusinessException(String message) {
            super(message);
        }
    }

    // Lấy danh sách voucher theo bộ lọc từ khóa code và trạng thái hiệu lực (kèm số lượng đơn đã áp dụng)
    public List<Promotion> findFiltered(String keyword, String statusFilter) {
        String trimmedKw = normalizeKeyword(keyword);
        String validStatus = normalizeStatusFilter(statusFilter);
        LocalDate today = LocalDate.now();

        StringBuilder jpql = new StringBuilder("SELECT p FROM Promotion p WHERE 1 = 1");
        if (!trimmedKw.isEmpty()) {
            jpql.append(" AND UPPER(p.code) LIKE :keyword ESCAPE '!'");
        }
        if ("active".equals(validStatus)) {
            jpql.append(" AND p.startDate <= :today AND p.endDate >= :today");
        } else if ("upcoming".equals(validStatus)) {
            jpql.append(" AND p.startDate > :today");
        } else if ("expired".equals(validStatus)) {
            jpql.append(" AND p.endDate < :today");
        }
        jpql.append(" ORDER BY p.promoId DESC");

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Promotion> query = em.createQuery(jpql.toString(), Promotion.class);
            if (!trimmedKw.isEmpty()) {
                query.setParameter("keyword", "%" + escapeLike(trimmedKw.toUpperCase(Locale.ROOT)) + "%");
            }
            if (!"all".equals(validStatus)) {
                query.setParameter("today", today);
            }
            List<Promotion> list = query.getResultList();
            populateOrderCounts(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    // Lấy danh sách các voucher đang trong thời gian hiệu lực (phục vụ gợi ý gọn trên trang thanh toán)
    public List<Promotion> findActivePromotions() {
        LocalDate today = LocalDate.now();
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                            "SELECT p FROM Promotion p WHERE p.startDate <= :today AND p.endDate >= :today "
                          + "ORDER BY p.endDate ASC, p.promoId DESC",
                            Promotion.class)
                    .setParameter("today", today)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    // Tìm voucher theo promo_id kèm số đơn đã dùng
    public Promotion findById(int promoId) {
        if (promoId <= 0) {
            return null;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Promotion promo = em.find(Promotion.class, promoId);
            if (promo != null) {
                em.detach(promo);
                promo.setOrderCount(countOrdersUsingPromoInternal(em, promoId));
            }
            return promo;
        } finally {
            em.close();
        }
    }

    // Tìm voucher theo mã code (không phân biệt hoa thường)
    public Promotion findByCode(String code) {
        String normalized = normalizeCode(code);
        if (normalized.isEmpty()) {
            return null;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Promotion> rows = em.createQuery(
                            "SELECT p FROM Promotion p WHERE UPPER(p.code) = :code",
                            Promotion.class)
                    .setParameter("code", normalized)
                    .setMaxResults(1)
                    .getResultList();
            if (rows.isEmpty()) {
                return null;
            }
            Promotion promo = rows.get(0);
            em.detach(promo);
            return promo;
        } finally {
            em.close();
        }
    }

    // Tra cứu voucher hợp lệ theo mã code và kiểm tra ngày hiện tại nằm trong [start_date, end_date]
    public Promotion findValidByCode(String code) {
        Promotion promo = findByCode(code);
        if (promo == null) {
            return null;
        }
        return promo.isActiveOn(LocalDate.now()) ? promo : null;
    }

    // Kiểm tra trùng mã voucher không phân biệt hoa thường (loại trừ chính excludePromoId khi cập nhật)
    public boolean existsByCode(String code, Integer excludePromoId) {
        String normalized = normalizeCode(code);
        if (normalized.isEmpty()) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return existsByCodeInternal(em, normalized, excludePromoId);
        } finally {
            em.close();
        }
    }

    // Đếm số lượng đơn hàng đang tham chiếu mã khuyến mãi
    public int countOrdersUsingPromo(int promoId) {
        if (promoId <= 0) {
            return 0;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return countOrdersUsingPromoInternal(em, promoId);
        } finally {
            em.close();
        }
    }

    // Tạo voucher mới trong 1 EntityTransaction (validate đầy đủ nghiệp vụ & trùng mã)
    public int insert(Promotion promo) {
        validatePromotionInput(promo);
        String normalizedCode = normalizeCode(promo.getCode());
        String normalizedType = promo.getDiscountType().trim().toUpperCase(Locale.ROOT);

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            if (existsByCodeInternal(em, normalizedCode, null)) {
                tx.rollback();
                throw new PromotionBusinessException(
                        "Mã giảm giá \"" + normalizedCode + "\" đã tồn tại, vui lòng chọn mã khác.");
            }

            Promotion entity = new Promotion();
            entity.setCode(normalizedCode);
            entity.setDiscountType(normalizedType);
            entity.setDiscountValue(promo.getDiscountValue().setScale(0));
            entity.setStartDate(promo.getStartDate());
            entity.setEndDate(promo.getEndDate());

            em.persist(entity);
            em.flush();
            tx.commit();
            return entity.getPromoId();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Cập nhật voucher hiện có trong 1 EntityTransaction
    public boolean update(Promotion promo) {
        if (promo == null || promo.getPromoId() <= 0) {
            throw new PromotionBusinessException("Mã khuyến mãi cần cập nhật không hợp lệ.");
        }
        validatePromotionInput(promo);
        String normalizedCode = normalizeCode(promo.getCode());
        String normalizedType = promo.getDiscountType().trim().toUpperCase(Locale.ROOT);

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Promotion managed = em.find(Promotion.class, promo.getPromoId());
            if (managed == null) {
                tx.rollback();
                return false;
            }
            if (existsByCodeInternal(em, normalizedCode, promo.getPromoId())) {
                tx.rollback();
                throw new PromotionBusinessException(
                        "Mã giảm giá \"" + normalizedCode + "\" đã được sử dụng bởi khuyến mãi khác.");
            }

            managed.setCode(normalizedCode);
            managed.setDiscountType(normalizedType);
            managed.setDiscountValue(promo.getDiscountValue().setScale(0));
            managed.setStartDate(promo.getStartDate());
            managed.setEndDate(promo.getEndDate());

            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Xóa voucher: chặn xóa nếu đã có đơn hàng tham chiếu trong bảng Orders
    public boolean delete(int promoId) {
        if (promoId <= 0) {
            return false;
        }
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Promotion managed = em.find(Promotion.class, promoId);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            int orderCount = countOrdersUsingPromoInternal(em, promoId);
            if (orderCount > 0) {
                tx.rollback();
                throw new PromotionBusinessException(
                        "Không thể xóa mã \"" + managed.getCode() + "\" vì đã được áp dụng cho "
                                + orderCount + " đơn hàng.");
            }
            em.remove(managed);
            tx.commit();
            return true;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Validate nghiệp vụ chung khớp 100% CHECK constraints của bảng Promotions
    public static void validatePromotionInput(Promotion promo) {
        if (promo == null) {
            throw new PromotionBusinessException("Dữ liệu mã khuyến mãi không hợp lệ.");
        }
        String code = normalizeCode(promo.getCode());
        if (code.isEmpty() || !CODE_PATTERN.matcher(code).matches()) {
            throw new PromotionBusinessException(
                    "Mã voucher phải từ 3 đến 30 ký tự, chỉ gồm chữ cái in hoa, chữ số, dấu gạch ngang (-) hoặc gạch dưới (_).");
        }
        String type = (promo.getDiscountType() != null)
                ? promo.getDiscountType().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!VALID_DISCOUNT_TYPES.contains(type)) {
            throw new PromotionBusinessException("Loại giảm giá không hợp lệ (chỉ chấp nhận PERCENT hoặc AMOUNT).");
        }
        BigDecimal value = promo.getDiscountValue();
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PromotionBusinessException("Giá trị giảm phải lớn hơn 0.");
        }
        if (value.stripTrailingZeros().scale() > 0) {
            throw new PromotionBusinessException("Giá trị giảm phải là số nguyên dương.");
        }
        if (Promotion.TYPE_PERCENT.equals(type) && value.compareTo(MAX_PERCENT_VALUE) > 0) {
            throw new PromotionBusinessException("Mức giảm theo phần trăm phải từ 1% đến 100%.");
        }
        if (Promotion.TYPE_AMOUNT.equals(type) && value.compareTo(MAX_AMOUNT_VALUE) > 0) {
            throw new PromotionBusinessException("Số tiền giảm cố định vượt quá giới hạn cho phép.");
        }
        if (promo.getStartDate() == null || promo.getEndDate() == null) {
            throw new PromotionBusinessException("Vui lòng chọn đầy đủ ngày bắt đầu và ngày kết thúc.");
        }
        if (promo.getEndDate().isBefore(promo.getStartDate())) {
            throw new PromotionBusinessException("Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.");
        }
    }

    public static String normalizeCode(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().toUpperCase(Locale.ROOT);
        return trimmed.length() > MAX_CODE_LENGTH ? trimmed.substring(0, MAX_CODE_LENGTH) : trimmed;
    }

    public static String normalizeStatusFilter(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "all";
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        return VALID_STATUS_FILTERS.contains(lower) ? lower : "all";
    }

    public static BigDecimal calculateDiscount(String discountType, BigDecimal discountValue, BigDecimal subtotal) {
        return Promotion.calculateDiscount(discountType, discountValue, subtotal);
    }

    public static BigDecimal calculateFinalAmount(String discountType, BigDecimal discountValue, BigDecimal subtotal) {
        return Promotion.calculateFinalAmount(discountType, discountValue, subtotal);
    }

    private boolean existsByCodeInternal(EntityManager em, String normalizedCode, Integer excludePromoId) {
        String jpql = (excludePromoId == null)
                ? "SELECT COUNT(p) FROM Promotion p WHERE UPPER(p.code) = :code"
                : "SELECT COUNT(p) FROM Promotion p WHERE UPPER(p.code) = :code AND p.promoId <> :excludeId";
        TypedQuery<Long> query = em.createQuery(jpql, Long.class)
                .setParameter("code", normalizedCode);
        if (excludePromoId != null) {
            query.setParameter("excludeId", excludePromoId);
        }
        Long count = query.getSingleResult();
        return count != null && count > 0;
    }

    private int countOrdersUsingPromoInternal(EntityManager em, int promoId) {
        Long count = em.createQuery(
                        "SELECT COUNT(o) FROM Order o WHERE o.promoId = :promoId",
                        Long.class)
                .setParameter("promoId", promoId)
                .getSingleResult();
        return count != null ? count.intValue() : 0;
    }

    private void populateOrderCounts(EntityManager em, List<Promotion> promotions) {
        if (promotions == null || promotions.isEmpty()) {
            return;
        }
        List<Integer> ids = promotions.stream().map(Promotion::getPromoId).toList();
        List<Object[]> rows = em.createQuery(
                        "SELECT o.promoId, COUNT(o) FROM Order o WHERE o.promoId IN (:ids) GROUP BY o.promoId",
                        Object[].class)
                .setParameter("ids", ids)
                .getResultList();
        Map<Integer, Integer> counts = new HashMap<>();
        for (Object[] row : rows) {
            if (row[0] instanceof Number idNum && row[1] instanceof Number cntNum) {
                counts.put(idNum.intValue(), cntNum.intValue());
            }
        }
        for (Promotion promo : promotions) {
            em.detach(promo);
            promo.setOrderCount(counts.getOrDefault(promo.getPromoId(), 0));
        }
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
                  .replace("_", "!_")
                  .replace("[", "![");
    }
}
