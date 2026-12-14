package com.coretech.dao;

import com.coretech.entity.ConsultationRequest;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ConsultationDAO {

    public static final List<String> VALID_PURPOSES = List.of(
            "Gaming",
            "Đồ họa - Render",
            "Lập trình",
            "Văn phòng - Học tập",
            "Nâng cấp linh kiện",
            "Khác"
    );

    public static final Set<String> VALID_STATUS_FILTERS = Set.of(
            "ALL",
            ConsultationRequest.STATUS_PENDING,
            ConsultationRequest.STATUS_ANSWERED,
            ConsultationRequest.STATUS_CLOSED
    );

    private static final Set<String> OPEN_STATUSES = Set.of(
            ConsultationRequest.STATUS_PENDING,
            ConsultationRequest.STATUS_ANSWERED
    );

    public static final BigDecimal MIN_BUDGET = new BigDecimal("1000000");
    public static final BigDecimal MAX_BUDGET = new BigDecimal("500000000");
    public static final int MAX_NOTE_LENGTH = 1000;
    public static final int MAX_RECOMMENDATION_LENGTH = 2000;

    public static class ConsultationBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public ConsultationBusinessException(String message) {
            super(message);
        }
    }

    public int create(int customerId, String purpose, BigDecimal budget, String note) {
        if (customerId <= 0) {
            throw new ConsultationBusinessException("Tài khoản gửi yêu cầu tư vấn không hợp lệ.");
        }
        String cleanPurpose = normalizePurpose(purpose);
        if (cleanPurpose == null) {
            throw new ConsultationBusinessException("Nhu cầu sử dụng không hợp lệ. Vui lòng chọn từ danh sách gợi ý.");
        }
        if (budget == null || budget.compareTo(MIN_BUDGET) < 0 || budget.compareTo(MAX_BUDGET) > 0) {
            throw new ConsultationBusinessException("Ngân sách dự kiến phải từ 1.000.000 ₫ đến 500.000.000 ₫.");
        }
        String cleanNote = (note != null) ? note.trim() : "";
        if (cleanNote.isEmpty()) {
            throw new ConsultationBusinessException("Vui lòng nhập mô tả nhu cầu cấu hình cần tư vấn.");
        }
        if (cleanNote.length() > MAX_NOTE_LENGTH) {
            throw new ConsultationBusinessException("Mô tả nhu cầu không được vượt quá " + MAX_NOTE_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ConsultationRequest req = new ConsultationRequest();
            req.setCustomerId(customerId);
            req.setStaffId(null);
            req.setPurpose(cleanPurpose);
            req.setBudget(budget);
            req.setNote(cleanNote);
            req.setStatus(ConsultationRequest.STATUS_PENDING);
            req.setRecommendation(null);
            req.setCreatedDate(LocalDateTime.now().withNano(0));
            req.setUpdatedDate(null);

            em.persist(req);
            em.flush();
            int generatedId = req.getRequestId();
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

    public List<ConsultationRequest> findByCustomerId(int customerId) {
        if (customerId <= 0) {
            return Collections.emptyList();
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<ConsultationRequest> list = em.createQuery(
                            "SELECT c FROM ConsultationRequest c "
                          + "LEFT JOIN FETCH c.customer "
                          + "LEFT JOIN FETCH c.staff "
                          + "WHERE c.customerId = :customerId "
                          + "ORDER BY c.requestId DESC",
                            ConsultationRequest.class)
                    .setParameter("customerId", customerId)
                    .getResultList();
            detachAndPopulate(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    public List<ConsultationRequest> findAll(String statusFilter) {
        String validStatus = normalizeStatusFilter(statusFilter);
        StringBuilder jpql = new StringBuilder(
                "SELECT c FROM ConsultationRequest c LEFT JOIN FETCH c.customer LEFT JOIN FETCH c.staff");
        if (!"ALL".equals(validStatus)) {
            jpql.append(" WHERE c.status = :status");
        }
        jpql.append(" ORDER BY CASE WHEN c.status = 'PENDING' THEN 0 WHEN c.status = 'ANSWERED' THEN 1 ELSE 2 END ASC, c.requestId DESC");

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<ConsultationRequest> query = em.createQuery(jpql.toString(), ConsultationRequest.class);
            if (!"ALL".equals(validStatus)) {
                query.setParameter("status", validStatus);
            }
            List<ConsultationRequest> list = query.getResultList();
            detachAndPopulate(em, list);
            return list;
        } finally {
            em.close();
        }
    }

    public Map<String, Long> countByStatus() {
        Map<String, Long> counts = new HashMap<>();
        counts.put("ALL", 0L);
        counts.put(ConsultationRequest.STATUS_PENDING, 0L);
        counts.put(ConsultationRequest.STATUS_ANSWERED, 0L);
        counts.put(ConsultationRequest.STATUS_CLOSED, 0L);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(
                            "SELECT c.status, COUNT(c) FROM ConsultationRequest c GROUP BY c.status",
                            Object[].class)
                    .getResultList();
            long total = 0L;
            for (Object[] row : rows) {
                String st = (String) row[0];
                long cnt = (row[1] instanceof Number) ? ((Number) row[1]).longValue() : 0L;
                if (st != null) {
                    counts.put(st, cnt);
                }
                total += cnt;
            }
            counts.put("ALL", total);
            return counts;
        } finally {
            em.close();
        }
    }

    public boolean reply(int requestId, int staffId, String recommendation) {
        if (requestId <= 0) {
            throw new ConsultationBusinessException("Mã phiếu tư vấn không hợp lệ.");
        }
        if (staffId <= 0) {
            throw new ConsultationBusinessException("Tài khoản nhân viên tư vấn không hợp lệ.");
        }
        String cleanRec = (recommendation != null) ? recommendation.trim() : "";
        if (cleanRec.isEmpty()) {
            throw new ConsultationBusinessException("Vui lòng nhập nội dung cấu hình đề xuất cho khách hàng.");
        }
        if (cleanRec.length() > MAX_RECOMMENDATION_LENGTH) {
            throw new ConsultationBusinessException(
                    "Nội dung tư vấn không được vượt quá " + MAX_RECOMMENDATION_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ConsultationRequest existing = em.find(ConsultationRequest.class, requestId);
            if (existing == null) {
                tx.rollback();
                throw new ConsultationBusinessException("Không tìm thấy phiếu tư vấn #" + requestId + ".");
            }
            String currentStatus = existing.getStatus();
            em.detach(existing);

            if (ConsultationRequest.STATUS_CLOSED.equals(currentStatus)) {
                tx.rollback();
                throw new ConsultationBusinessException(
                        "Phiếu tư vấn #" + requestId + " đã đóng, không thể chỉnh sửa phản hồi.");
            }

            int updated = em.createQuery(
                            "UPDATE ConsultationRequest c "
                          + "SET c.staffId = :staffId, c.recommendation = :rec, "
                          + "    c.status = :answered, c.updatedDate = :now "
                          + "WHERE c.requestId = :id AND c.status IN (:openStatuses)")
                    .setParameter("staffId", staffId)
                    .setParameter("rec", cleanRec)
                    .setParameter("answered", ConsultationRequest.STATUS_ANSWERED)
                    .setParameter("now", LocalDateTime.now().withNano(0))
                    .setParameter("id", requestId)
                    .setParameter("openStatuses", OPEN_STATUSES)
                    .executeUpdate();

            if (updated != 1) {
                tx.rollback();
                throw new ConsultationBusinessException(
                        "Trạng thái phiếu tư vấn #" + requestId + " vừa thay đổi, vui lòng tải lại trang.");
            }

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

    public boolean close(int requestId, int actorId, boolean isStaffOrAdmin) {
        if (requestId <= 0) {
            throw new ConsultationBusinessException("Mã phiếu tư vấn không hợp lệ.");
        }
        if (actorId <= 0) {
            throw new ConsultationBusinessException("Tài khoản thực hiện thao tác không hợp lệ.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            ConsultationRequest existing = em.find(ConsultationRequest.class, requestId);
            if (existing == null) {
                tx.rollback();
                throw new ConsultationBusinessException("Không tìm thấy phiếu tư vấn #" + requestId + ".");
            }
            int ownerId = existing.getCustomerId();
            String currentStatus = existing.getStatus();
            em.detach(existing);

            if (!isStaffOrAdmin && ownerId != actorId) {
                tx.rollback();
                throw new ConsultationBusinessException("Bạn không có quyền đóng phiếu tư vấn này.");
            }
            if (ConsultationRequest.STATUS_CLOSED.equals(currentStatus)) {
                tx.rollback();
                throw new ConsultationBusinessException("Phiếu tư vấn #" + requestId + " đã được đóng trước đó.");
            }

            String jpql = isStaffOrAdmin
                    ? "UPDATE ConsultationRequest c SET c.status = :closed, c.updatedDate = :now "
                      + "WHERE c.requestId = :id AND c.status IN (:openStatuses)"
                    : "UPDATE ConsultationRequest c SET c.status = :closed, c.updatedDate = :now "
                      + "WHERE c.requestId = :id AND c.customerId = :actorId AND c.status IN (:openStatuses)";

            var query = em.createQuery(jpql)
                    .setParameter("closed", ConsultationRequest.STATUS_CLOSED)
                    .setParameter("now", LocalDateTime.now().withNano(0))
                    .setParameter("id", requestId)
                    .setParameter("openStatuses", OPEN_STATUSES);
            if (!isStaffOrAdmin) {
                query.setParameter("actorId", actorId);
            }

            int updated = query.executeUpdate();
            if (updated != 1) {
                tx.rollback();
                throw new ConsultationBusinessException(
                        "Không thể đóng phiếu tư vấn #" + requestId + " vì trạng thái vừa thay đổi.");
            }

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

    public static String normalizePurpose(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (String valid : VALID_PURPOSES) {
            if (valid.equals(trimmed)) {
                return valid;
            }
        }
        return null;
    }

    public static String normalizeStatusFilter(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "ALL";
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return VALID_STATUS_FILTERS.contains(upper) ? upper : "ALL";
    }

    private void detachAndPopulate(EntityManager em, List<ConsultationRequest> list) {
        for (ConsultationRequest c : list) {
            if (c.getCustomer() != null) {
                c.setCustomerName(c.getCustomer().getFullname());
                c.setCustomerUsername(c.getCustomer().getUsername());
                c.setCustomerPhone(c.getCustomer().getPhone());
            }
            if (c.getStaff() != null) {
                c.setStaffName(c.getStaff().getFullname());
            }
            em.detach(c);
            c.setCustomer(null);
            c.setStaff(null);
        }
    }
}
