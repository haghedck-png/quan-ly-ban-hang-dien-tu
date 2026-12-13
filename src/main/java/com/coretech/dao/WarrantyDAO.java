package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.WarrantyRequest;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class WarrantyDAO {

    public static final int MAX_DESCRIPTION_LENGTH = 500;
    public static final int MAX_NOTE_LENGTH = 500;
    private static final int MAX_KEYWORD_LENGTH = 100;

    public static final Set<String> VALID_REQUEST_TYPES = Set.of(
            WarrantyRequest.TYPE_WARRANTY,
            WarrantyRequest.TYPE_RETURN_BASIC,
            WarrantyRequest.TYPE_RETURN_COMPLEX
    );

    public static final Set<String> VALID_STATUSES = Set.of(
            WarrantyRequest.STATUS_RECEIVED,
            WarrantyRequest.STATUS_PROCESSING,
            WarrantyRequest.STATUS_DONE,
            WarrantyRequest.STATUS_RETURNED,
            WarrantyRequest.STATUS_REJECTED
    );

    public static final String STATUS_FILTER_CLOSED = "CLOSED";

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

    public static class WarrantyBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public WarrantyBusinessException(String message) {
            super(message);
        }
    }

    public List<WarrantyRequest> findFiltered(String keyword, String status, String requestType,
                                              int page, int pageSize) {
        String validType = normalizeValidRequestType(requestType);
        Set<String> allowedTypes = (validType != null) ? Set.of(validType) : null;
        return findFilteredByTypes(keyword, status, allowedTypes, page, pageSize);
    }

    public List<WarrantyRequest> findFilteredByTypes(String keyword, String status, Collection<String> allowedTypes,
                                                     int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String trimmedKw = normalizeKeyword(keyword);
        Integer numericRequestId = parseRequestIdKeyword(trimmedKw);
        String validStatus = normalizeFilterStatus(status);
        List<String> validTypes = sanitizeAllowedTypes(allowedTypes);
        if (allowedTypes != null && validTypes.isEmpty()) {
            return Collections.emptyList();
        }

        String jpql = SELECT_PROJECTION_JPQL
                + buildWhereClause(trimmedKw, numericRequestId, validStatus, validTypes)
                + " ORDER BY w.requestId DESC";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Object[]> query = em.createQuery(jpql, Object[].class);
            applyFilterParameters(query, trimmedKw, numericRequestId, validStatus, validTypes);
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

    public long countFiltered(String keyword, String status, String requestType) {
        String validType = normalizeValidRequestType(requestType);
        Set<String> allowedTypes = (validType != null) ? Set.of(validType) : null;
        return countFilteredByTypes(keyword, status, allowedTypes);
    }

    public long countFilteredByTypes(String keyword, String status, Collection<String> allowedTypes) {
        String trimmedKw = normalizeKeyword(keyword);
        Integer numericRequestId = parseRequestIdKeyword(trimmedKw);
        String validStatus = normalizeFilterStatus(status);
        List<String> validTypes = sanitizeAllowedTypes(allowedTypes);
        if (allowedTypes != null && validTypes.isEmpty()) {
            return 0L;
        }

        String jpql = "SELECT COUNT(w) "
                + BASE_JOIN_JPQL
                + buildWhereClause(trimmedKw, numericRequestId, validStatus, validTypes);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery(jpql, Long.class);
            applyFilterParameters(query, trimmedKw, numericRequestId, validStatus, validTypes);
            Long count = query.getSingleResult();
            return count != null ? count : 0L;
        } finally {
            em.close();
        }
    }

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

    public List<WarrantyRequest> findByCustomerId(int customerId) {
        if (customerId <= 0) {
            return Collections.emptyList();
        }

        String jpql = SELECT_PROJECTION_JPQL
                + "WHERE w.userId = :customerId "
                + "ORDER BY w.requestId DESC";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(jpql, Object[].class)
                    .setParameter("customerId", customerId)
                    .getResultList();
            List<WarrantyRequest> results = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                results.add(mapProjectionRow(em, row));
            }
            return results;
        } finally {
            em.close();
        }
    }

    public OrderDetail findEligibleCompletedOrderDetail(int customerId, int orderId, int productId) {
        if (customerId <= 0 || orderId <= 0 || productId <= 0) {
            return null;
        }

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(
                            "SELECT od, p.productName, c.categoryName, p.imageUrl "
                          + "FROM OrderDetail od "
                          + "JOIN od.order o "
                          + "JOIN od.product p "
                          + "LEFT JOIN p.category c "
                          + "WHERE o.orderId = :orderId "
                          + "  AND o.customerId = :customerId "
                          + "  AND o.status = :completed "
                          + "  AND od.productId = :productId",
                            Object[].class)
                    .setParameter("orderId", orderId)
                    .setParameter("customerId", customerId)
                    .setParameter("completed", Order.STATUS_COMPLETED)
                    .setParameter("productId", productId)
                    .setMaxResults(1)
                    .getResultList();
            if (rows.isEmpty()) {
                return null;
            }
            Object[] row = rows.get(0);
            OrderDetail od = (OrderDetail) row[0];
            em.detach(od);
            od.setOrder(null);
            od.setProduct(null);
            od.setProductName((String) row[1]);
            od.setCategoryName((String) row[2]);
            od.setProductImageUrl((String) row[3]);
            return od;
        } finally {
            em.close();
        }
    }

    public int createRequest(int customerId, int orderId, int productId, String requestType, String reason) {
        if (customerId <= 0) {
            throw new WarrantyBusinessException("Tài khoản gửi yêu cầu không hợp lệ.");
        }
        if (orderId <= 0 || productId <= 0) {
            throw new WarrantyBusinessException("Thông tin đơn hàng hoặc sản phẩm không hợp lệ.");
        }
        String validType = normalizeValidRequestType(requestType);
        if (validType == null) {
            throw new WarrantyBusinessException(
                    "Loại yêu cầu không hợp lệ. Vui lòng chọn Bảo hành, Đổi trả cơ bản hoặc Khiếu nại / Đổi trả phức tạp.");
        }
        String trimmedReason = (reason != null) ? reason.trim() : "";
        if (trimmedReason.isEmpty()) {
            throw new WarrantyBusinessException("Vui lòng mô tả chi tiết lý do bảo hành hoặc đổi trả.");
        }
        if (trimmedReason.length() > MAX_DESCRIPTION_LENGTH) {
            throw new WarrantyBusinessException(
                    "Mô tả lý do không được vượt quá " + MAX_DESCRIPTION_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Order order = em.find(Order.class, orderId);
            if (order == null || order.getCustomerId() != customerId) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Không tìm thấy đơn hàng #" + orderId + " thuộc tài khoản của bạn.");
            }
            String orderStatus = order.getStatus();
            em.detach(order);

            if (!Order.STATUS_COMPLETED.equals(orderStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Chỉ có thể gửi yêu cầu bảo hành hoặc đổi trả cho đơn hàng đã hoàn thành (COMPLETED).");
            }

            List<OrderDetail> details = em.createQuery(
                            "SELECT od FROM OrderDetail od "
                          + "WHERE od.orderId = :orderId AND od.productId = :productId",
                            OrderDetail.class)
                    .setParameter("orderId", orderId)
                    .setParameter("productId", productId)
                    .setMaxResults(1)
                    .getResultList();
            if (details.isEmpty()) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Sản phẩm không nằm trong chi tiết đơn hàng #" + orderId + ".");
            }
            int orderDetailId = details.get(0).getOrderDetailId();
            em.detach(details.get(0));

            Long openCount = em.createQuery(
                            "SELECT COUNT(w) FROM WarrantyRequest w "
                          + "WHERE w.orderDetailId = :odId AND w.status NOT IN (:terminal)",
                            Long.class)
                    .setParameter("odId", orderDetailId)
                    .setParameter("terminal", TERMINAL_STATUSES)
                    .getSingleResult();
            if (openCount != null && openCount > 0) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Sản phẩm này trong đơn #" + orderId + " đang có một yêu cầu bảo hành/đổi trả chưa kết thúc.");
            }

            WarrantyRequest request = new WarrantyRequest();
            request.setOrderDetailId(orderDetailId);
            request.setUserId(customerId);
            request.setTechStaffId(null);
            request.setRequestType(validType);
            request.setIssueDescription(trimmedReason);
            request.setResolutionNote(null);
            request.setStatus(WarrantyRequest.STATUS_RECEIVED);
            request.setCreatedDate(LocalDateTime.now().withNano(0));

            em.persist(request);
            em.flush();
            int generatedId = request.getRequestId();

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

    public Map<String, Long> countSummary() {
        return countSummaryByTypes(null);
    }

    public Map<String, Long> countSummaryByTypes(Collection<String> allowedTypes) {
        Map<String, Long> summary = new HashMap<>();
        summary.put("ALL", 0L);
        for (String st : VALID_STATUSES) {
            summary.put(st, 0L);
        }

        List<String> validTypes = sanitizeAllowedTypes(allowedTypes);
        if (allowedTypes != null && validTypes.isEmpty()) {
            return summary;
        }

        StringBuilder jpql = new StringBuilder("SELECT w.status, COUNT(w) FROM WarrantyRequest w");
        if (!validTypes.isEmpty()) {
            jpql.append(" WHERE w.requestType IN (:types)");
        }
        jpql.append(" GROUP BY w.status");

        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Object[]> query = em.createQuery(jpql.toString(), Object[].class);
            if (!validTypes.isEmpty()) {
                query.setParameter("types", validTypes);
            }
            List<Object[]> rows = query.getResultList();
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

    public boolean updateStatus(int requestId, String nextStatus, int techStaffId) {
        return updateStatus(requestId, nextStatus, techStaffId, null, null);
    }

    public boolean updateStatus(int requestId, String nextStatus, int staffId,
                                String resolutionNote, Collection<String> allowedRequestTypes) {
        if (requestId <= 0) {
            throw new WarrantyBusinessException("Mã phiếu bảo hành/đổi trả không hợp lệ.");
        }
        if (staffId <= 0) {
            throw new WarrantyBusinessException("Tài khoản nhân viên xử lý không hợp lệ.");
        }
        String targetStatus = normalizeValidStatus(nextStatus);
        if (targetStatus == null) {
            throw new WarrantyBusinessException("Trạng thái đích không hợp lệ.");
        }
        String trimmedNote = (resolutionNote != null) ? resolutionNote.trim() : null;
        if (trimmedNote != null && trimmedNote.length() > MAX_NOTE_LENGTH) {
            throw new WarrantyBusinessException(
                    "Ghi chú kết quả xử lý không được vượt quá " + MAX_NOTE_LENGTH + " ký tự.");
        }
        boolean hasNoteUpdate = trimmedNote != null && !trimmedNote.isEmpty();

        List<String> validAllowedTypes = sanitizeAllowedTypes(allowedRequestTypes);
        if (allowedRequestTypes != null && validAllowedTypes.isEmpty()) {
            throw new WarrantyBusinessException("Bạn không có quyền xử lý loại phiếu này.");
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
            String currentType = existing.getRequestType();
            em.detach(existing);

            if (!validAllowedTypes.isEmpty() && !validAllowedTypes.contains(currentType)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Bạn không có thẩm quyền xử lý phiếu #" + requestId + " thuộc loại " + currentType + ".");
            }

            if (TERMINAL_STATUSES.contains(currentStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Phiếu #" + requestId + " đã ở trạng thái kết thúc (" + currentStatus
                                + "), không thể thay đổi trạng thái.");
            }

            List<String> allowedCurrentStatuses = resolveAllowedSourceStatuses(targetStatus);
            if (allowedCurrentStatuses.isEmpty() || !allowedCurrentStatuses.contains(currentStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Không thể chuyển phiếu #" + requestId + " từ trạng thái \"" + currentStatus
                                + "\" sang \"" + targetStatus + "\".");
            }

            StringBuilder jpql = new StringBuilder(
                    "UPDATE WarrantyRequest w SET w.status = :nextStatus, w.techStaffId = :staffId");
            if (hasNoteUpdate) {
                jpql.append(", w.resolutionNote = :note");
            }
            jpql.append(" WHERE w.requestId = :id AND w.status IN (:allowedCurrentStatuses)");
            if (!validAllowedTypes.isEmpty()) {
                jpql.append(" AND w.requestType IN (:allowedTypes)");
            }

            Query updateQuery = em.createQuery(jpql.toString())
                    .setParameter("nextStatus", targetStatus)
                    .setParameter("staffId", staffId)
                    .setParameter("id", requestId)
                    .setParameter("allowedCurrentStatuses", allowedCurrentStatuses);
            if (hasNoteUpdate) {
                updateQuery.setParameter("note", trimmedNote);
            }
            if (!validAllowedTypes.isEmpty()) {
                updateQuery.setParameter("allowedTypes", validAllowedTypes);
            }

            int updatedRows = updateQuery.executeUpdate();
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

    public boolean escalateToAdmin(int requestId, int staffId, String note) {
        if (requestId <= 0) {
            throw new WarrantyBusinessException("Mã phiếu cần chuyển cấp không hợp lệ.");
        }
        if (staffId <= 0) {
            throw new WarrantyBusinessException("Tài khoản nhân viên chuyển cấp không hợp lệ.");
        }
        String trimmedNote = (note != null) ? note.trim() : "";
        if (trimmedNote.length() > MAX_NOTE_LENGTH) {
            throw new WarrantyBusinessException(
                    "Ghi chú chuyển cấp không được vượt quá " + MAX_NOTE_LENGTH + " ký tự.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            WarrantyRequest existing = em.find(WarrantyRequest.class, requestId);
            if (existing == null) {
                tx.rollback();
                throw new WarrantyBusinessException("Không tìm thấy phiếu #" + requestId + ".");
            }
            String currentStatus = existing.getStatus();
            String currentType = existing.getRequestType();
            String existingNote = existing.getResolutionNote();
            em.detach(existing);

            if (TERMINAL_STATUSES.contains(currentStatus)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Phiếu #" + requestId + " đã kết thúc (" + currentStatus + "), không thể chuyển lên Admin.");
            }
            if (!WarrantyRequest.TYPE_RETURN_BASIC.equals(currentType)) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Chỉ phiếu đổi trả cơ bản (RETURN_BASIC) đang mở mới có thể chuyển lên Admin xử lý.");
            }

            String finalNote = !trimmedNote.isEmpty()
                    ? trimmedNote
                    : (existingNote != null && !existingNote.isBlank()
                        ? existingNote
                        : "Nhân viên bán hàng chuyển lên Quản trị viên xử lý khiếu nại / đổi trả phức tạp.");

            int updatedRows = em.createQuery(
                            "UPDATE WarrantyRequest w "
                          + "SET w.requestType = :complexType, w.techStaffId = :staffId, w.resolutionNote = :note "
                          + "WHERE w.requestId = :id AND w.requestType = :basicType AND w.status NOT IN (:terminal)")
                    .setParameter("complexType", WarrantyRequest.TYPE_RETURN_COMPLEX)
                    .setParameter("staffId", staffId)
                    .setParameter("note", finalNote)
                    .setParameter("id", requestId)
                    .setParameter("basicType", WarrantyRequest.TYPE_RETURN_BASIC)
                    .setParameter("terminal", TERMINAL_STATUSES)
                    .executeUpdate();

            if (updatedRows != 1) {
                tx.rollback();
                throw new WarrantyBusinessException(
                        "Không thể chuyển phiếu #" + requestId + " lên Admin vì trạng thái phiếu vừa thay đổi.");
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

    public static String normalizeValidRequestType(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return VALID_REQUEST_TYPES.contains(upper) ? upper : null;
    }

    public long countOpenByType(String requestType) {
        String validType = normalizeValidRequestType(requestType);
        if (validType == null) {
            return 0L;
        }
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery(
                            "SELECT COUNT(w) FROM WarrantyRequest w "
                          + "WHERE w.requestType = :type AND w.status NOT IN (:terminal)",
                            Long.class)
                    .setParameter("type", validType)
                    .setParameter("terminal", TERMINAL_STATUSES)
                    .getSingleResult();
            return cnt != null ? cnt : 0L;
        } finally {
            em.close();
        }
    }

    public long countCompletedWarrantyThisMonth() {
        LocalDateTime startOfMonth = LocalDateTime.now()
                .withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Long cnt = em.createQuery(
                            "SELECT COUNT(w) FROM WarrantyRequest w "
                          + "WHERE w.requestType = :type "
                          + "  AND w.status IN (:completedStatuses) "
                          + "  AND w.createdDate >= :startOfMonth",
                            Long.class)
                    .setParameter("type", WarrantyRequest.TYPE_WARRANTY)
                    .setParameter("completedStatuses", Set.of(WarrantyRequest.STATUS_DONE, WarrantyRequest.STATUS_RETURNED))
                    .setParameter("startOfMonth", startOfMonth)
                    .getSingleResult();
            return cnt != null ? cnt : 0L;
        } finally {
            em.close();
        }
    }

    public List<WarrantyRequest> findOpenByType(String requestType, int limit) {
        String validType = normalizeValidRequestType(requestType);
        if (validType == null) {
            return Collections.emptyList();
        }
        int safeLimit = limit > 0 ? Math.min(limit, 20) : 6;
        String jpql = SELECT_PROJECTION_JPQL
                + "WHERE w.requestType = :type AND w.status NOT IN (:terminal) "
                + "ORDER BY w.requestId DESC";
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createQuery(jpql, Object[].class)
                    .setParameter("type", validType)
                    .setParameter("terminal", TERMINAL_STATUSES)
                    .setMaxResults(safeLimit)
                    .getResultList();
            List<WarrantyRequest> results = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                results.add(mapProjectionRow(em, row));
            }
            return results;
        } finally {
            em.close();
        }
    }

    public static String normalizeValidStatus(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        return VALID_STATUSES.contains(upper) ? upper : null;
    }

    public static String normalizeFilterStatus(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if (STATUS_FILTER_CLOSED.equals(upper)) {
            return STATUS_FILTER_CLOSED;
        }
        return VALID_STATUSES.contains(upper) ? upper : null;
    }

    private List<String> sanitizeAllowedTypes(Collection<String> allowedTypes) {
        if (allowedTypes == null) {
            return Collections.emptyList();
        }
        List<String> valid = new ArrayList<>();
        for (String t : allowedTypes) {
            String norm = normalizeValidRequestType(t);
            if (norm != null && !valid.contains(norm)) {
                valid.add(norm);
            }
        }
        return valid;
    }

    private String buildWhereClause(String keyword, Integer numericRequestId,
                                    String validStatus, List<String> validTypes) {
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
        if (STATUS_FILTER_CLOSED.equals(validStatus)) {
            where.append(" AND w.status IN (:closedStatuses)");
        } else if (validStatus != null) {
            where.append(" AND w.status = :status");
        }
        if (validTypes != null && !validTypes.isEmpty()) {
            where.append(" AND w.requestType IN (:requestTypes)");
        }
        return where.toString();
    }

    private void applyFilterParameters(TypedQuery<?> query, String keyword, Integer numericRequestId,
                                       String validStatus, List<String> validTypes) {
        if (keyword != null && !keyword.isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword.toLowerCase(Locale.ROOT)) + "%");
            if (numericRequestId != null) {
                query.setParameter("requestIdKw", numericRequestId);
            }
        }
        if (STATUS_FILTER_CLOSED.equals(validStatus)) {
            query.setParameter("closedStatuses", TERMINAL_STATUSES);
        } else if (validStatus != null) {
            query.setParameter("status", validStatus);
        }
        if (validTypes != null && !validTypes.isEmpty()) {
            query.setParameter("requestTypes", validTypes);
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

    private String escapeLike(String raw) {
        return raw.replace("!", "!!")
                  .replace("%", "!%")
                  .replace("_", "!_");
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
