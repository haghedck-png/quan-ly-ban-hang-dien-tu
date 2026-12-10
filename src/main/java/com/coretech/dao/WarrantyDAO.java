package com.coretech.dao;

import com.coretech.entity.WarrantyRequest;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// DAO quản lý yêu cầu bảo hành / đổi trả (WarrantyRequests) bằng 100% JPQL tham số hóa và máy trạng thái nguyên tử
public class WarrantyDAO {

    private static final int MAX_KEYWORD_LENGTH = 100;

    // Whitelist khớp chính xác CHECK constraint của bảng WarrantyRequests trong QLBHDTnew.sql
    public static final Set<String> VALID_REQUEST_TYPES = Set.of(
            WarrantyRequest.TYPE_WARRANTY,
            WarrantyRequest.TYPE_RETURN
    );

    public static final Set<String> VALID_STATUSES = Set.of(
            WarrantyRequest.STATUS_RECEIVED,
            WarrantyRequest.STATUS_PROCESSING,
            WarrantyRequest.STATUS_DONE,
            WarrantyRequest.STATUS_RETURNED,
            WarrantyRequest.STATUS_REJECTED
    );

    public static final Set<String> TERMINAL_STATUSES = Set.of(
            WarrantyRequest.STATUS_RETURNED,
            WarrantyRequest.STATUS_REJECTED
    );

    private static final String BASE_JOIN_JPQL =
            "FROM WarrantyRequest w "
          + "JOIN w.customer c "
          + "LEFT JOIN w.techStaff t "
          + "JOIN w.orderDetail od "
          + "JOIN od.product p "
          + "JOIN od.order o ";

    private static final String SELECT_PROJECTION_JPQL =
            "SELECT w, c.fullname, c.username, c.phone, t.fullname, "
          + "       p.productId, p.productName, p.specs, "
          + "       o.orderId, o.status, od.quantity, od.unitPrice "
          + BASE_JOIN_JPQL;

    // Ngoại lệ nghiệp vụ bảo hành / đổi trả (trạng thái không hợp lệ, chuyển ngược, phiếu đã kết thúc, không tồn tại)
    public static class WarrantyBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public WarrantyBusinessException(String message) {
            super(message);
        }
    }

    // Lọc & phân trang danh sách phiếu bảo hành (sắp xếp request_id DESC, chống tràn offset bằng long, nạp đủ @Transient)
    public List<WarrantyRequest> findFiltered(String keyword, String status, String requestType,
                                              int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String trimmedKw = normalizeKeyword(keyword);
        Integer numericRequestId = parseRequestIdKeyword(trimmedKw);
        String validStatus = normalizeValidStatus(status);
        String validType = normalizeValidRequestType(requestType);

        String jpql = SELECT_PROJECTION_JPQL
                + buildWhereClause(trimmedKw, numericRequestId, validStatus, validType)
                + " ORDER BY w.requestId DESC";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Object[]> query = em.createQuery(jpql, Object[].class);
            applyFilterParameters(query, trimmedKw, numericRequestId, validStatus, validType);
            query.setFirstResult((int) offset);
            query.setMaxResults(safePageSize);

            List<Object[]> rows = query.getResultList();
            List<WarrantyRequest> results = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                results.add(mapProjectionRow(em, row));
            }
            return results;
        } finally {
            em.close();
        }
    }

    // Đếm tổng số phiếu bảo hành khớp bộ lọc phục vụ phân trang
    public long countFiltered(String keyword, String status, String requestType) {
        String trimmedKw = normalizeKeyword(keyword);
        Integer numericRequestId = parseRequestIdKeyword(trimmedKw);
        String validStatus = normalizeValidStatus(status);
        String validType = normalizeValidRequestType(requestType);

        String jpql = "SELECT COUNT(w) "
                + BASE_JOIN_JPQL
                + buildWhereClause(trimmedKw, numericRequestId, validStatus, validType);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery(jpql, Long.class);
            applyFilterParameters(query, trimmedKw, numericRequestId, validStatus, validType);
            Long count = query.getSingleResult();
            return count != null ? count : 0L;
        } finally {
            em.close();
        }
    }

    // Nạp đầy đủ chi tiết 1 phiếu bảo hành kèm thông tin khách hàng, đơn hàng gốc, sản phẩm và kỹ thuật viên
    public WarrantyRequest findById(int requestId) {
        if (requestId <= 0) {
            return null;
        }

        String jpql = SELECT_PROJECTION_JPQL + "WHERE w.requestId = :id";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(jpql, Object[].class)
                    .setParameter("id", requestId)
                    .setMaxResults(1)
                    .getResultList();
            if (rows.isEmpty()) {
                return null;
            }
            return mapProjectionRow(em, rows.get(0));
        } finally {
            em.close();
        }
    }

    // Đếm nhanh số phiếu theo từng trạng thái cho thanh thống kê đầu trang (khớp CHECK constraint QLBHDTnew)
    public Map<String, Long> countSummary() {
        Map<String, Long> summary = new HashMap<>();
        summary.put("ALL", 0L);
        for (String st : VALID_STATUSES) {
            summary.put(st, 0L);
        }

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(
                            "SELECT w.status, COUNT(w) FROM WarrantyRequest w GROUP BY w.status",
                            Object[].class)
                    .getResultList();
            long total = 0L;
            for (Object[] row : rows) {
                String st = (String) row[0];
                long cnt = (row[1] instanceof Number) ? ((Number) row[1]).longValue() : 0L;
                if (st != null) {
                    summary.put(st, cnt);
                }
                total += cnt;
            }
            summary.put("ALL", total);
            return summary;
        } finally {
            em.close();
        }
    }

    // Cập nhật trạng thái nguyên tử theo máy trạng thái tiến 1 chiều và gán tech_staff_id của người xử lý
    public boolean updateStatus(int requestId, String nextStatus, int techStaffId) {
        if (requestId <= 0) {
            throw new WarrantyBusinessException("Mã phiếu bảo hành/đổi trả không hợp lệ.");
        }
        if (techStaffId <= 0) {
            throw new WarrantyBusinessException("Tài khoản kỹ thuật viên xử lý không hợp lệ.");
        }
        String targetStatus = normalizeValidStatus(nextStatus);
        if (targetStatus == null) {
            throw new WarrantyBusinessException("Trạng thái đích không hợp lệ.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            WarrantyRequest existing = em.find(WarrantyRequest.class, requestId);
            if (existing == null) {
                tx.rollback();
                throw new WarrantyBusinessException("Không tìm thấy phiếu bảo hành/đổi trả #" + requestId + ".");
            }
            String currentStatus = existing.getStatus();
            em.detach(existing);

            // 1. Chặn tuyệt đối việc chỉnh sửa phiếu đã ở trạng thái kết thúc (RETURNED / REJECTED)
            if (TERMINAL_STATUSES.contains(currentStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Phiếu #" + requestId + " đã ở trạng thái kết thúc (" + currentStatus
                                + "), không thể thay đổi trạng thái.");
            }

            // 2. Kiểm tra máy trạng thái tiến 1 chiều (không cho chuyển ngược hoặc nhảy cóc sai quy trình)
            List<String> allowedCurrentStatuses = resolveAllowedSourceStatuses(targetStatus);
            if (allowedCurrentStatuses.isEmpty() || !allowedCurrentStatuses.contains(currentStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Không thể chuyển phiếu #" + requestId + " từ trạng thái \"" + currentStatus
                                + "\" sang \"" + targetStatus + "\".");
            }

            // 3. UPDATE JPQL có điều kiện nguyên tử chống race condition và ghi nhận tech_staff_id
            int updatedRows = em.createQuery(
                            "UPDATE WarrantyRequest w "
                          + "SET w.status = :nextStatus, w.techStaffId = :techStaffId "
                          + "WHERE w.requestId = :id AND w.status IN (:allowedCurrentStatuses)")
                    .setParameter("nextStatus", targetStatus)
                    .setParameter("techStaffId", techStaffId)
                    .setParameter("id", requestId)
                    .setParameter("allowedCurrentStatuses", allowedCurrentStatuses)
                    .executeUpdate();

            if (updatedRows != 1) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Trạng thái phiếu #" + requestId + " vừa thay đổi bởi thao tác khác, vui lòng tải lại trang.");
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

    // Máy trạng thái tiến 1 chiều khớp CHECK constraint QLBHDTnew:
    // RECEIVED -> PROCESSING | REJECTED
    // PROCESSING -> DONE | RETURNED | REJECTED
    // DONE -> RETURNED
    // RETURNED / REJECTED: trạng thái kết thúc
    public static List<String> resolveAllowedSourceStatuses(String targetStatus) {
        if (WarrantyRequest.STATUS_PROCESSING.equals(targetStatus)) {
            return List.of(WarrantyRequest.STATUS_RECEIVED);
        }
        if (WarrantyRequest.STATUS_DONE.equals(targetStatus)) {
            return List.of(WarrantyRequest.STATUS_PROCESSING);
        }
        if (WarrantyRequest.STATUS_RETURNED.equals(targetStatus)) {
            return List.of(WarrantyRequest.STATUS_PROCESSING, WarrantyRequest.STATUS_DONE);
        }
        if (WarrantyRequest.STATUS_REJECTED.equals(targetStatus)) {
            return List.of(WarrantyRequest.STATUS_RECEIVED, WarrantyRequest.STATUS_PROCESSING);
        }
        return Collections.emptyList();
    }

    private String buildWhereClause(String keyword, Integer numericRequestId,
                                    String validStatus, String validType) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (LOWER(c.fullname) LIKE :keyword ESCAPE '!' ")
                 .append("OR LOWER(c.username) LIKE :keyword ESCAPE '!' ")
                 .append("OR LOWER(p.productName) LIKE :keyword ESCAPE '!' ")
                 .append("OR LOWER(w.issueDescription) LIKE :keyword ESCAPE '!'");
            if (numericRequestId != null) {
                where.append(" OR w.requestId = :requestIdKw");
            }
            where.append(")");
        }
        if (validStatus != null) {
            where.append(" AND w.status = :status");
        }
        if (validType != null) {
            where.append(" AND w.requestType = :requestType");
        }
        return where.toString();
    }

    private void applyFilterParameters(TypedQuery<?> query, String keyword, Integer numericRequestId,
                                       String validStatus, String validType) {
        if (keyword != null && !keyword.isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%");
            if (numericRequestId != null) {
                query.setParameter("requestIdKw", numericRequestId);
            }
        }
        if (validStatus != null) {
            query.setParameter("status", validStatus);
        }
        if (validType != null) {
            query.setParameter("requestType", validType);
        }
    }

    private WarrantyRequest mapProjectionRow(EntityManager em, Object[] row) {
        WarrantyRequest w = (WarrantyRequest) row[0];
        em.detach(w);
        w.setOrderDetail(null);
        w.setCustomer(null);
        w.setTechStaff(null);

        w.setCustomerName((String) row[1]);
        w.setCustomerUsername((String) row[2]);
        w.setCustomerPhone((String) row[3]);
        w.setTechStaffName((String) row[4]);
        w.setProductId(row[5] instanceof Number ? ((Number) row[5]).intValue() : 0);
        w.setProductName((String) row[6]);
        w.setProductSpecs((String) row[7]);
        w.setOrderId(row[8] instanceof Number ? ((Number) row[8]).intValue() : 0);
        w.setOrderStatus((String) row[9]);
        w.setQuantity(row[10] instanceof Number ? ((Number) row[10]).intValue() : 0);
        w.setUnitPrice(toBigDecimal(row[11]));
        return w;
    }

    private String normalizeKeyword(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        return trimmed.length() > MAX_KEYWORD_LENGTH ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
    }

    private Integer parseRequestIdKeyword(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return null;
        }
        String candidate = keyword.startsWith("#") ? keyword.substring(1).trim() : keyword;
        if (!candidate.matches("^\\d{1,9}$")) {
            return null;
        }
        try {
            int val = Integer.parseInt(candidate);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String normalizeValidStatus(String status) {
        if (status == null || status.trim().isEmpty()) {
            return null;
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        return VALID_STATUSES.contains(upper) ? upper : null;
    }

    private String normalizeValidRequestType(String requestType) {
        if (requestType == null || requestType.trim().isEmpty()) {
            return null;
        }
        String upper = requestType.trim().toUpperCase(Locale.ROOT);
        return VALID_REQUEST_TYPES.contains(upper) ? upper : null;
    }

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                  .replace("%", "!%")
                  .replace("_", "!_")
                  .replace("[", "![");
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) {
            return BigDecimal.ZERO;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        return new BigDecimal(val.toString());
    }
}
