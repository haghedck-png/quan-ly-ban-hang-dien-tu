package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.Product;
import com.coretech.entity.Promotion;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Query;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// DAO quản lý đơn hàng (Orders & OrderDetails) bằng JPA/Hibernate 6 với transaction nguyên tử, chống IDOR và máy trạng thái
public class OrderDAO {

    private static final int MAX_SHIPPING_ADDRESS_LENGTH = 255;

    public static final Set<String> VALID_STATUSES = Set.of(
            Order.STATUS_PENDING,
            Order.STATUS_PENDING_APPROVAL,
            Order.STATUS_CONFIRMED,
            Order.STATUS_SHIPPING,
            Order.STATUS_COMPLETED,
            Order.STATUS_CANCELLED
    );

    public static final Set<String> VALID_PAYMENT_METHODS = Set.of(
            Order.PAYMENT_METHOD_COD,
            Order.PAYMENT_METHOD_BANK_TRANSFER
    );

    public static final Set<String> VALID_PAYMENT_STATUSES = Set.of(
            Order.PAYMENT_STATUS_UNPAID,
            Order.PAYMENT_STATUS_PAID
    );

    private static final String SELECT_ORDER_SUMMARY_SQL =
            "SELECT o.order_id, o.customer_id, o.staff_id, o.promo_id, o.order_channel, "
          + "       o.status, o.shipping_address, o.created_date, pr.code AS promo_code, "
          + "       ISNULL((SELECT SUM(od.quantity * od.unit_price) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_amount, "
          + "       ISNULL((SELECT SUM(od.quantity) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_quantity, "
          + "       pr.discount_type AS promo_discount_type, pr.discount_value AS promo_discount_value, "
          + "       o.payment_method, o.payment_status "
          + "FROM Orders o "
          + "LEFT JOIN Promotions pr ON o.promo_id = pr.promo_id ";

    private static final String SELECT_STAFF_ORDER_SUMMARY_SQL =
            "SELECT o.order_id, o.customer_id, o.staff_id, o.promo_id, o.order_channel, "
          + "       o.status, o.shipping_address, o.created_date, pr.code AS promo_code, "
          + "       ISNULL((SELECT SUM(od.quantity * od.unit_price) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_amount, "
          + "       ISNULL((SELECT SUM(od.quantity) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_quantity, "
          + "       pr.discount_type AS promo_discount_type, pr.discount_value AS promo_discount_value, "
          + "       o.payment_method, o.payment_status, "
          + "       cu.fullname AS customer_name, cu.username AS customer_username, cu.phone AS customer_phone, "
          + "       st.fullname AS staff_name "
          + "FROM Orders o "
          + "INNER JOIN Users cu ON o.customer_id = cu.user_id "
          + "LEFT JOIN Users st ON o.staff_id = st.user_id "
          + "LEFT JOIN Promotions pr ON o.promo_id = pr.promo_id ";

    private static final String SELECT_ORDER_DETAILS_SQL =
            "SELECT od.order_detail_id, od.order_id, od.product_id, od.quantity, od.unit_price, "
          + "       p.product_name, c.category_name, p.image_url "
          + "FROM OrderDetails od "
          + "LEFT JOIN Products p ON od.product_id = p.product_id "
          + "LEFT JOIN Categories c ON p.category_id = c.category_id "
          + "WHERE od.order_id = :orderId "
          + "ORDER BY od.order_detail_id ASC";

    // Ngoại lệ nghiệp vụ đơn hàng (giỏ rỗng, hết hàng, sai trạng thái, không đủ quyền duyệt đơn lớn)
    public static class OrderBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public OrderBusinessException(String message) {
            super(message);
        }
    }

    // Đặt hàng nguyên tử trong 1 EntityTransaction (mặc định COD, không mã giảm giá — giữ tương thích chữ ký cũ)
    public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities) {
        return placeOrder(userId, shippingAddress, productQuantities, null, Order.PAYMENT_METHOD_COD);
    }

    // Đặt hàng nguyên tử trong 1 EntityTransaction (mặc định COD — giữ tương thích chữ ký cũ)
    public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities, String promoCode) {
        return placeOrder(userId, shippingAddress, productQuantities, promoCode, Order.PAYMENT_METHOD_COD);
    }

    // Đặt hàng nguyên tử trong 1 EntityTransaction: lấy giá thật từ DB, xác thực mã giảm giá & phương thức thanh toán, trừ tồn kho, ép UNPAID, lưu Orders + OrderDetails
    public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities,
                          String promoCode, String paymentMethod) {
        if (userId <= 0) {
            throw new OrderBusinessException("Tài khoản đặt hàng không hợp lệ.");
        }
        if (shippingAddress == null || shippingAddress.trim().isEmpty()) {
            throw new OrderBusinessException("Vui lòng nhập địa chỉ giao hàng.");
        }
        String trimmedAddress = shippingAddress.trim();
        if (trimmedAddress.length() > MAX_SHIPPING_ADDRESS_LENGTH) {
            throw new OrderBusinessException("Địa chỉ giao hàng không được vượt quá 255 ký tự.");
        }
        String normalizedPaymentMethod = normalizeValidPaymentMethod(paymentMethod);
        if (normalizedPaymentMethod == null) {
            throw new OrderBusinessException(
                    "Phương thức thanh toán không hợp lệ. Vui lòng chọn Thanh toán khi nhận hàng (COD) hoặc Chuyển khoản ngân hàng.");
        }
        if (productQuantities == null || productQuantities.isEmpty()) {
            throw new OrderBusinessException("Giỏ hàng đang trống, không thể đặt hàng.");
        }

        List<Integer> sortedProductIds = new ArrayList<>(productQuantities.size());
        for (Map.Entry<Integer, Integer> entry : productQuantities.entrySet()) {
            Integer productId = entry.getKey();
            Integer quantity = entry.getValue();
            if (productId == null || productId <= 0) {
                throw new OrderBusinessException("Mã sản phẩm trong giỏ hàng không hợp lệ.");
            }
            if (quantity == null || quantity <= 0) {
                throw new OrderBusinessException("Số lượng đặt mua phải lớn hơn 0.");
            }
            sortedProductIds.add(productId);
        }
        // Sắp xếp tăng dần theo product_id để tránh deadlock khi nhiều đơn đặt chéo sản phẩm
        Collections.sort(sortedProductIds);

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            List<OrderDetail> detailsToPersist = new ArrayList<>(sortedProductIds.size());
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (int productId : sortedProductIds) {
                int quantity = productQuantities.get(productId);
                Product product = em.find(Product.class, productId);
                if (product == null) {
                    throw new OrderBusinessException("Sản phẩm #" + productId + " không tồn tại.");
                }

                String productName = product.getProductName();
                boolean available = product.isAvailable();
                int currentStock = product.getStockQuantity();
                BigDecimal unitPrice = product.getPrice();
                // Tách khỏi persistence context ngay sau khi đọc để tránh Hibernate ghi đè tồn kho khi flush
                em.detach(product);

                if (!available) {
                    throw new OrderBusinessException("Sản phẩm \"" + productName + "\" hiện đã ngừng kinh doanh.");
                }
                if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                    throw new OrderBusinessException("Đơn giá sản phẩm \"" + productName + "\" không hợp lệ.");
                }

                // Trừ tồn kho có điều kiện nguyên tử trực tiếp tại SQL Server
                int updatedRows = em.createQuery(
                                "UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty "
                              + "WHERE p.productId = :id AND p.isAvailable = true AND p.stockQuantity >= :qty")
                        .setParameter("qty", quantity)
                        .setParameter("id", productId)
                        .executeUpdate();
                if (updatedRows != 1) {
                    throw new OrderBusinessException(
                            "Sản phẩm \"" + productName + "\" không đủ tồn kho (còn " + currentStock + ") hoặc đã ngừng bán.");
                }

                totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));

                OrderDetail detail = new OrderDetail();
                detail.setProductId(productId);
                detail.setQuantity(quantity);
                detail.setUnitPrice(unitPrice);
                detailsToPersist.add(detail);
            }

            // Xác thực lại mã giảm giá trực tiếp trong cùng EntityTransaction (tuyệt đối không tin số tiền giảm từ client)
            Integer appliedPromoId = null;
            BigDecimal finalPayableAmount = totalAmount;
            String normalizedPromoCode = (promoCode != null) ? promoCode.trim().toUpperCase(Locale.ROOT) : "";
            if (!normalizedPromoCode.isEmpty()) {
                List<Promotion> promos = em.createQuery(
                                "SELECT p FROM Promotion p WHERE UPPER(p.code) = :code",
                                Promotion.class)
                        .setParameter("code", normalizedPromoCode)
                        .setMaxResults(1)
                        .getResultList();
                if (promos.isEmpty()) {
                    throw new OrderBusinessException(
                            "Mã giảm giá \"" + normalizedPromoCode + "\" không tồn tại.");
                }
                Promotion promo = promos.get(0);
                LocalDate today = LocalDate.now();
                if (promo.getStartDate() != null && today.isBefore(promo.getStartDate())) {
                    throw new OrderBusinessException(
                            "Mã giảm giá \"" + promo.getCode() + "\" chưa đến thời gian áp dụng.");
                }
                if (promo.getEndDate() != null && today.isAfter(promo.getEndDate())) {
                    throw new OrderBusinessException(
                            "Mã giảm giá \"" + promo.getCode() + "\" đã hết hạn sử dụng.");
                }
                appliedPromoId = promo.getPromoId();
                finalPayableAmount = promo.calculateFinalAmount(totalAmount);
            }

            // Đơn có tổng thanh toán cuối từ 50.000.000 đ trở lên tự động chuyển PENDING_APPROVAL chờ Admin duyệt
            String initialStatus = (finalPayableAmount.compareTo(Order.APPROVAL_THRESHOLD) >= 0)
                    ? Order.STATUS_PENDING_APPROVAL
                    : Order.STATUS_PENDING;

            Order order = new Order();
            order.setCustomerId(userId);
            order.setStaffId(null);
            order.setPromoId(appliedPromoId);
            order.setOrderChannel(Order.CHANNEL_ONLINE);
            order.setStatus(initialStatus);
            order.setShippingAddress(trimmedAddress);
            order.setCreatedDate(LocalDateTime.now().withNano(0));
            order.setPaymentMethod(normalizedPaymentMethod);
            // Ép cứng trạng thái thanh toán UNPAID ở tầng server, tuyệt đối không tin client
            order.setPaymentStatus(Order.PAYMENT_STATUS_UNPAID);

            em.persist(order);
            em.flush();

            int generatedOrderId = order.getOrderId();
            for (OrderDetail detail : detailsToPersist) {
                detail.setOrderId(generatedOrderId);
                em.persist(detail);
            }

            tx.commit();
            return generatedOrderId;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    // Lấy danh sách đơn hàng của đúng customer_id, sắp xếp mới nhất trước kèm tổng tiền và tổng số lượng
    @SuppressWarnings("unchecked")
    public List<Order> findByUserId(int userId) {
        if (userId <= 0) {
            return Collections.emptyList();
        }

        String sql = SELECT_ORDER_SUMMARY_SQL
                + "WHERE o.customer_id = :userId "
                + "ORDER BY o.order_id DESC";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("userId", userId)
                    .getResultList();
            List<Order> orders = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                orders.add(mapOrderSummaryRow(row));
            }
            return orders;
        } finally {
            em.close();
        }
    }

    // Lấy chi tiết 1 đơn hàng kèm danh sách OrderDetail khi khớp đồng thời order_id và customer_id (chống IDOR)
    @SuppressWarnings("unchecked")
    public Order findByIdAndUserId(int orderId, int userId) {
        if (orderId <= 0 || userId <= 0) {
            return null;
        }

        String sql = SELECT_ORDER_SUMMARY_SQL
                + "WHERE o.order_id = :orderId AND o.customer_id = :userId";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> orderRows = em.createNativeQuery(sql)
                    .setParameter("orderId", orderId)
                    .setParameter("userId", userId)
                    .getResultList();
            if (orderRows.isEmpty()) {
                return null;
            }

            Order order = mapOrderSummaryRow(orderRows.get(0));
            order.setItems(loadOrderDetails(em, orderId));
            return order;
        } finally {
            em.close();
        }
    }

    // Khách tự hủy đơn PENDING/PENDING_APPROVAL chưa thanh toán của chính mình và hoàn tồn kho nguyên tử (chống IDOR, chống hủy đơn đã PAID & hủy đúp)
    public boolean cancelOrderByCustomer(int orderId, int userId) {
        if (orderId <= 0 || userId <= 0) {
            return false;
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            // Cập nhật trạng thái có điều kiện nguyên tử TRƯỚC để khóa dòng đơn hàng, chặn hủy đúp và chặn đơn đã thanh toán PAID
            int updatedRows = em.createQuery(
                            "UPDATE Order o SET o.status = :cancelled "
                          + "WHERE o.orderId = :orderId "
                          + "  AND o.customerId = :customerId "
                          + "  AND o.status IN (:pending, :pendingApproval) "
                          + "  AND o.paymentStatus <> :paid")
                    .setParameter("cancelled", Order.STATUS_CANCELLED)
                    .setParameter("orderId", orderId)
                    .setParameter("customerId", userId)
                    .setParameter("pending", Order.STATUS_PENDING)
                    .setParameter("pendingApproval", Order.STATUS_PENDING_APPROVAL)
                    .setParameter("paid", Order.PAYMENT_STATUS_PAID)
                    .executeUpdate();

            if (updatedRows != 1) {
                Order existing = em.find(Order.class, orderId);
                if (existing != null
                        && existing.getCustomerId() == userId
                        && (Order.STATUS_PENDING.equals(existing.getStatus())
                            || Order.STATUS_PENDING_APPROVAL.equals(existing.getStatus()))
                        && Order.PAYMENT_STATUS_PAID.equals(existing.getPaymentStatus())) {
                    tx.rollback();
                    throw new OrderBusinessException(
                            "Đơn hàng #" + orderId + " đã được thanh toán nên không thể tự hủy. Vui lòng liên hệ nhân viên bán hàng để được hỗ trợ hoàn tiền.");
                }
                tx.rollback();
                return false;
            }

            restoreStockForOrder(em, orderId);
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

    // ==================== QUẢN LÝ & XỬ LÝ ĐƠN HÀNG PHÍA SALES / ADMIN (/staff/sales/orders) ====================

    // Lấy danh sách đơn hàng toàn hệ thống theo bộ lọc & phân trang (giữ tương thích chữ ký cũ)
    public List<Order> findAllFiltered(String keyword, String status, int page, int pageSize) {
        return findAllFiltered(keyword, status, null, null, page, pageSize);
    }

    // Lấy danh sách đơn hàng toàn hệ thống có lọc thêm phương thức & trạng thái thanh toán (chống tràn offset)
    @SuppressWarnings("unchecked")
    public List<Order> findAllFiltered(String keyword, String status, String paymentMethod, String paymentStatus,
                                       int page, int pageSize) {
        int safePage = Math.max(1, page);
        int safePageSize = pageSize > 0 ? pageSize : 10;
        long offset = (long) (safePage - 1) * safePageSize;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            return Collections.emptyList();
        }

        String normalizedStatus = normalizeValidStatus(status);
        String normalizedPayMethod = normalizeValidPaymentMethod(paymentMethod);
        String normalizedPayStatus = normalizeValidPaymentStatus(paymentStatus);
        String trimmedKw = normalizeKeyword(keyword);
        Integer numericOrderId = parseOrderIdKeyword(trimmedKw);

        String sql = SELECT_STAFF_ORDER_SUMMARY_SQL
                + buildStaffWhereClause(trimmedKw, numericOrderId, normalizedStatus, normalizedPayMethod, normalizedPayStatus)
                + " ORDER BY o.order_id DESC "
                + " OFFSET :offset ROWS FETCH NEXT :pageSize ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyStaffFilterParameters(query, trimmedKw, numericOrderId, normalizedStatus, normalizedPayMethod, normalizedPayStatus);
            query.setParameter("offset", (int) offset);
            query.setParameter("pageSize", safePageSize);

            List<Object[]> rows = query.getResultList();
            List<Order> orders = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                orders.add(mapStaffOrderSummaryRow(row));
            }
            return orders;
        } finally {
            em.close();
        }
    }

    // Đếm tổng số đơn hàng khớp bộ lọc phục vụ phân trang khu vực Sales/Admin (giữ tương thích chữ ký cũ)
    public long countAllFiltered(String keyword, String status) {
        return countAllFiltered(keyword, status, null, null);
    }

    // Đếm tổng số đơn hàng khớp bộ lọc kèm phương thức & trạng thái thanh toán
    public long countAllFiltered(String keyword, String status, String paymentMethod, String paymentStatus) {
        String normalizedStatus = normalizeValidStatus(status);
        String normalizedPayMethod = normalizeValidPaymentMethod(paymentMethod);
        String normalizedPayStatus = normalizeValidPaymentStatus(paymentStatus);
        String trimmedKw = normalizeKeyword(keyword);
        Integer numericOrderId = parseOrderIdKeyword(trimmedKw);

        String sql = "SELECT COUNT(*) FROM Orders o "
                + "INNER JOIN Users cu ON o.customer_id = cu.user_id "
                + buildStaffWhereClause(trimmedKw, numericOrderId, normalizedStatus, normalizedPayMethod, normalizedPayStatus);

        EntityManager em = JPAUtil.getEntityManager();
        try {
            Query query = em.createNativeQuery(sql);
            applyStaffFilterParameters(query, trimmedKw, numericOrderId, normalizedStatus, normalizedPayMethod, normalizedPayStatus);
            Object result = query.getSingleResult();
            return (result instanceof Number) ? ((Number) result).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    // Lấy chi tiết đầy đủ 1 đơn hàng cho Sales/Admin (kèm khách hàng, nhân viên xử lý, promoCode, danh sách sản phẩm)
    @SuppressWarnings("unchecked")
    public Order findByIdForStaff(int orderId) {
        if (orderId <= 0) {
            return null;
        }
        String sql = SELECT_STAFF_ORDER_SUMMARY_SQL + "WHERE o.order_id = :orderId";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("orderId", orderId)
                    .getResultList();
            if (rows.isEmpty()) {
                return null;
            }
            Order order = mapStaffOrderSummaryRow(rows.get(0));
            order.setItems(loadOrderDetails(em, orderId));
            return order;
        } finally {
            em.close();
        }
    }

    // Đếm nhanh số đơn theo từng trạng thái cho thanh thống kê đầu trang (kèm khóa "ALL")
    @SuppressWarnings("unchecked")
    public Map<String, Long> countByStatus() {
        Map<String, Long> counts = new HashMap<>();
        counts.put("ALL", 0L);
        for (String st : VALID_STATUSES) {
            counts.put(st, 0L);
        }

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(
                            "SELECT status, COUNT(*) FROM Orders GROUP BY status")
                    .getResultList();
            long total = 0L;
            for (Object[] row : rows) {
                String st = (String) row[0];
                long c = (row[1] instanceof Number) ? ((Number) row[1]).longValue() : 0L;
                if (st != null) {
                    counts.put(st, c);
                }
                total += c;
            }
            counts.put("ALL", total);
            return counts;
        } finally {
            em.close();
        }
    }

    public long countPendingBankReconciliation() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object val = em.createNativeQuery(
                            "SELECT COUNT(*) FROM Orders "
                          + "WHERE payment_method = 'BANK_TRANSFER' AND payment_status = 'UNPAID' AND status <> 'CANCELLED'")
                    .getSingleResult();
            return (val instanceof Number) ? ((Number) val).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    public long countCompletedThisMonth() {
        LocalDate firstOfMonth = LocalDate.now().withDayOfMonth(1);
        EntityManager em = JPAUtil.getEntityManager();
        try {
            Object val = em.createNativeQuery(
                            "SELECT COUNT(*) FROM Orders "
                          + "WHERE status = 'COMPLETED' AND created_date >= :startTs")
                    .setParameter("startTs", Timestamp.valueOf(firstOfMonth.atStartOfDay()))
                    .getSingleResult();
            return (val instanceof Number) ? ((Number) val).longValue() : 0L;
        } finally {
            em.close();
        }
    }

    @SuppressWarnings("unchecked")
    public List<Order> findUrgentOrdersForSales(int limit) {
        int safeLimit = limit > 0 ? Math.min(limit, 20) : 6;
        String sql = SELECT_STAFF_ORDER_SUMMARY_SQL
                + "WHERE o.status = 'PENDING' "
                + "   OR (o.payment_method = 'BANK_TRANSFER' AND o.payment_status = 'UNPAID' AND o.status <> 'CANCELLED') "
                + "ORDER BY o.order_id DESC "
                + "OFFSET 0 ROWS FETCH NEXT :limit ROWS ONLY";

        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<Object[]> rows = em.createNativeQuery(sql)
                    .setParameter("limit", safeLimit)
                    .getResultList();
            List<Order> result = new ArrayList<>(rows.size());
            for (Object[] row : rows) {
                result.add(mapStaffOrderSummaryRow(row));
            }
            return result;
        } finally {
            em.close();
        }
    }

    // Xác nhận đã nhận thanh toán nguyên tử có điều kiện (UNPAID & chưa CANCELLED -> PAID)
    public boolean confirmPayment(int orderId, int staffId) {
        if (orderId <= 0) {
            throw new OrderBusinessException("Mã đơn hàng không hợp lệ.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Order existing = em.find(Order.class, orderId);
            if (existing == null) {
                tx.rollback();
                throw new OrderBusinessException("Không tìm thấy đơn hàng #" + orderId + ".");
            }
            String currentStatus = existing.getStatus();
            String currentPaymentStatus = existing.getPaymentStatus();
            em.detach(existing);

            if (Order.STATUS_CANCELLED.equals(currentStatus)) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Không thể xác nhận thanh toán vì đơn hàng #" + orderId + " đã bị hủy.");
            }
            if (Order.PAYMENT_STATUS_PAID.equals(currentPaymentStatus)) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Đơn hàng #" + orderId + " đã được xác nhận thanh toán trước đó.");
            }

            int updatedRows;
            if (staffId > 0) {
                updatedRows = em.createQuery(
                                "UPDATE Order o SET o.paymentStatus = :paid, o.staffId = :staffId "
                              + "WHERE o.orderId = :id AND o.paymentStatus = :unpaid AND o.status <> :cancelled")
                        .setParameter("paid", Order.PAYMENT_STATUS_PAID)
                        .setParameter("staffId", staffId)
                        .setParameter("id", orderId)
                        .setParameter("unpaid", Order.PAYMENT_STATUS_UNPAID)
                        .setParameter("cancelled", Order.STATUS_CANCELLED)
                        .executeUpdate();
            } else {
                updatedRows = em.createQuery(
                                "UPDATE Order o SET o.paymentStatus = :paid "
                              + "WHERE o.orderId = :id AND o.paymentStatus = :unpaid AND o.status <> :cancelled")
                        .setParameter("paid", Order.PAYMENT_STATUS_PAID)
                        .setParameter("id", orderId)
                        .setParameter("unpaid", Order.PAYMENT_STATUS_UNPAID)
                        .setParameter("cancelled", Order.STATUS_CANCELLED)
                        .executeUpdate();
            }

            if (updatedRows != 1) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Trạng thái thanh toán của đơn hàng #" + orderId + " vừa thay đổi, vui lòng tải lại trang.");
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

    // Cập nhật trạng thái đơn hàng theo máy trạng thái chuẩn (overload không ghi staffId)
    public boolean updateOrderStatus(int orderId, String nextStatus, boolean isAdmin) {
        return updateOrderStatus(orderId, nextStatus, 0, isAdmin);
    }

    // Cập nhật trạng thái đơn hàng nguyên tử: kiểm tra máy trạng thái, quyền duyệt đơn lớn, ràng buộc thanh toán & chống hoàn kho đúp
    public boolean updateOrderStatus(int orderId, String nextStatus, int staffId, boolean isAdmin) {
        if (orderId <= 0) {
            throw new OrderBusinessException("Mã đơn hàng không hợp lệ.");
        }
        String targetStatus = normalizeValidStatus(nextStatus);
        if (targetStatus == null) {
            throw new OrderBusinessException("Trạng thái đích không hợp lệ.");
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            Order existing = em.find(Order.class, orderId);
            if (existing == null) {
                tx.rollback();
                throw new OrderBusinessException("Không tìm thấy đơn hàng #" + orderId + ".");
            }
            String currentStatus = existing.getStatus();
            String currentPaymentMethod = existing.getPaymentMethod();
            String currentPaymentStatus = existing.getPaymentStatus();
            em.detach(existing);

            // 1. Chặn sửa đơn đã kết thúc (COMPLETED / CANCELLED)
            if (Order.STATUS_COMPLETED.equals(currentStatus) || Order.STATUS_CANCELLED.equals(currentStatus)) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Đơn hàng #" + orderId + " đã kết thúc (" + currentStatus + "), không thể thay đổi trạng thái.");
            }

            // 2. Quy tắc đơn lớn PENDING_APPROVAL: CHỈ ADMIN được phê duyệt hoặc từ chối/hủy
            if (Order.STATUS_PENDING_APPROVAL.equals(currentStatus) && !isAdmin) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Chỉ Quản trị viên (ADMIN) mới có quyền phê duyệt hoặc hủy đơn hàng lớn đang chờ duyệt.");
            }

            // 3. Xác định tập trạng thái nguồn hợp lệ theo máy trạng thái tiến 1 chiều (khớp CHECK constraint QLBHDTnew)
            List<String> allowedCurrentStatuses = resolveAllowedSourceStatuses(targetStatus, isAdmin);
            if (allowedCurrentStatuses.isEmpty() || !allowedCurrentStatuses.contains(currentStatus)) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Không thể chuyển đơn hàng #" + orderId + " từ \"" + currentStatus + "\" sang \"" + targetStatus + "\".");
            }

            // 3b. Ràng buộc chéo khi chuyển sang COMPLETED: đơn BANK_TRANSFER bắt buộc phải đã PAID
            boolean autoMarkPaidForCod = false;
            boolean requireAlreadyPaid = false;
            if (Order.STATUS_COMPLETED.equals(targetStatus)) {
                if (Order.PAYMENT_METHOD_BANK_TRANSFER.equals(currentPaymentMethod)) {
                    if (!Order.PAYMENT_STATUS_PAID.equals(currentPaymentStatus)) {
                        tx.rollback();
                        throw new OrderBusinessException(
                                "Đơn hàng chuyển khoản #" + orderId + " chưa được xác nhận thanh toán. Vui lòng xác nhận đã nhận chuyển khoản trước khi hoàn thành đơn.");
                    }
                    requireAlreadyPaid = true;
                } else {
                    autoMarkPaidForCod = true;
                }
            }

            // 4. UPDATE có điều kiện nguyên tử chống race condition và chống hoàn kho đúp
            StringBuilder jpql = new StringBuilder("UPDATE Order o SET o.status = :nextStatus");
            if (autoMarkPaidForCod) {
                jpql.append(", o.paymentStatus = :paidStatus");
            }
            if (staffId > 0) {
                jpql.append(", o.staffId = :staffId");
            }
            jpql.append(" WHERE o.orderId = :orderId AND o.status IN (:allowed)");
            if (requireAlreadyPaid) {
                jpql.append(" AND o.paymentStatus = :paidStatus");
            }

            Query updateQuery = em.createQuery(jpql.toString())
                    .setParameter("nextStatus", targetStatus)
                    .setParameter("orderId", orderId)
                    .setParameter("allowed", allowedCurrentStatuses);
            if (autoMarkPaidForCod || requireAlreadyPaid) {
                updateQuery.setParameter("paidStatus", Order.PAYMENT_STATUS_PAID);
            }
            if (staffId > 0) {
                updateQuery.setParameter("staffId", staffId);
            }

            int updatedRows = updateQuery.executeUpdate();
            if (updatedRows != 1) {
                tx.rollback();
                throw new OrderBusinessException(
                        "Trạng thái đơn hàng #" + orderId + " vừa thay đổi bởi thao tác khác, vui lòng tải lại trang.");
            }

            // 5. Khi chuyển sang CANCELLED thành công (updatedRows == 1) mới cộng hoàn tồn kho
            if (Order.STATUS_CANCELLED.equals(targetStatus)) {
                restoreStockForOrder(em, orderId);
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

    // Máy trạng thái tiến 1 chiều: PENDING_APPROVAL --(ADMIN)--> CONFIRMED --> SHIPPING --> COMPLETED; PENDING --> CONFIRMED; CANCELLED từ các trạng thái chưa kết thúc
    private List<String> resolveAllowedSourceStatuses(String targetStatus, boolean isAdmin) {
        if (Order.STATUS_CONFIRMED.equals(targetStatus)) {
            return isAdmin
                    ? List.of(Order.STATUS_PENDING, Order.STATUS_PENDING_APPROVAL)
                    : List.of(Order.STATUS_PENDING);
        }
        if (Order.STATUS_SHIPPING.equals(targetStatus)) {
            return List.of(Order.STATUS_CONFIRMED);
        }
        if (Order.STATUS_COMPLETED.equals(targetStatus)) {
            return List.of(Order.STATUS_SHIPPING);
        }
        if (Order.STATUS_CANCELLED.equals(targetStatus)) {
            return isAdmin
                    ? List.of(Order.STATUS_PENDING, Order.STATUS_PENDING_APPROVAL, Order.STATUS_CONFIRMED, Order.STATUS_SHIPPING)
                    : List.of(Order.STATUS_PENDING, Order.STATUS_CONFIRMED, Order.STATUS_SHIPPING);
        }
        return Collections.emptyList();
    }

    private void restoreStockForOrder(EntityManager em, int orderId) {
        List<OrderDetail> details = em.createQuery(
                        "SELECT od FROM OrderDetail od WHERE od.orderId = :orderId ORDER BY od.productId ASC",
                        OrderDetail.class)
                .setParameter("orderId", orderId)
                .getResultList();

        for (OrderDetail detail : details) {
            em.createQuery(
                            "UPDATE Product p SET p.stockQuantity = p.stockQuantity + :qty "
                          + "WHERE p.productId = :productId")
                    .setParameter("qty", detail.getQuantity())
                    .setParameter("productId", detail.getProductId())
                    .executeUpdate();
        }
    }

    @SuppressWarnings("unchecked")
    private List<OrderDetail> loadOrderDetails(EntityManager em, int orderId) {
        List<Object[]> detailRows = em.createNativeQuery(SELECT_ORDER_DETAILS_SQL)
                .setParameter("orderId", orderId)
                .getResultList();
        List<OrderDetail> items = new ArrayList<>(detailRows.size());
        for (Object[] row : detailRows) {
            items.add(mapOrderDetailRow(row));
        }
        return items;
    }

    private String buildStaffWhereClause(String keyword, Integer numericOrderId, String normalizedStatus,
                                         String normalizedPayMethod, String normalizedPayStatus) {
        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (cu.fullname LIKE :keyword ESCAPE '\\' ")
                 .append("OR cu.username LIKE :keyword ESCAPE '\\' ")
                 .append("OR o.shipping_address LIKE :keyword ESCAPE '\\'");
            if (numericOrderId != null) {
                where.append(" OR o.order_id = :orderIdKw");
            }
            where.append(")");
        }
        if (normalizedStatus != null) {
            where.append(" AND o.status = :status");
        }
        if (normalizedPayMethod != null) {
            where.append(" AND o.payment_method = :paymentMethod");
        }
        if (normalizedPayStatus != null) {
            where.append(" AND o.payment_status = :paymentStatus");
        }
        return where.toString();
    }

    private void applyStaffFilterParameters(Query query, String keyword, Integer numericOrderId, String normalizedStatus,
                                            String normalizedPayMethod, String normalizedPayStatus) {
        if (keyword != null && !keyword.isEmpty()) {
            query.setParameter("keyword", "%" + escapeLike(keyword) + "%");
            if (numericOrderId != null) {
                query.setParameter("orderIdKw", numericOrderId);
            }
        }
        if (normalizedStatus != null) {
            query.setParameter("status", normalizedStatus);
        }
        if (normalizedPayMethod != null) {
            query.setParameter("paymentMethod", normalizedPayMethod);
        }
        if (normalizedPayStatus != null) {
            query.setParameter("paymentStatus", normalizedPayStatus);
        }
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return "";
        }
        String trimmed = keyword.trim();
        return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
    }

    private Integer parseOrderIdKeyword(String keyword) {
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

    public static String normalizeValidPaymentMethod(String paymentMethod) {
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            return null;
        }
        String upper = paymentMethod.trim().toUpperCase(Locale.ROOT);
        return VALID_PAYMENT_METHODS.contains(upper) ? upper : null;
    }

    public static String normalizeValidPaymentStatus(String paymentStatus) {
        if (paymentStatus == null || paymentStatus.trim().isEmpty()) {
            return null;
        }
        String upper = paymentStatus.trim().toUpperCase(Locale.ROOT);
        return VALID_PAYMENT_STATUSES.contains(upper) ? upper : null;
    }

    private String escapeLike(String raw) {
        return raw.replace("\\", "\\\\")
                  .replace("%", "\\%")
                  .replace("_", "\\_")
                  .replace("[", "\\[");
    }

    private Order mapOrderSummaryRow(Object[] row) {
        Order order = new Order();
        order.setOrderId(((Number) row[0]).intValue());
        order.setCustomerId(((Number) row[1]).intValue());
        order.setStaffId(toNullableInteger(row[2]));
        order.setPromoId(toNullableInteger(row[3]));
        String channel = trimToNull((String) row[4]);
        String status = trimToNull((String) row[5]);
        String shippingAddress = (row[6] != null) ? row[6].toString().trim() : "";
        order.setOrderChannel(channel != null ? channel : Order.CHANNEL_ONLINE);
        order.setStatus(status != null ? status : Order.STATUS_PENDING);
        order.setShippingAddress(shippingAddress);
        order.setCreatedDate(toLocalDateTime(row[7]));
        order.setPromoCode(trimToNull((String) row[8]));
        BigDecimal subtotal = toBigDecimal(row[9]);
        order.setTotalAmount(subtotal);
        order.setTotalQuantity(row[10] instanceof Number ? ((Number) row[10]).intValue() : 0);

        String promoType = trimToNull((String) row[11]);
        BigDecimal promoValue = (row[12] != null) ? toBigDecimal(row[12]) : null;
        order.setPromoDiscountType(promoType);
        order.setPromoDiscountValue(promoValue);
        BigDecimal discount = Promotion.calculateDiscount(promoType, promoValue, subtotal);
        order.setDiscountAmount(discount);
        order.setFinalAmount(Promotion.calculateFinalAmount(promoType, promoValue, subtotal));
        String payMethod = trimToNull((String) row[13]);
        String payStatus = trimToNull((String) row[14]);
        order.setPaymentMethod(payMethod != null ? payMethod : Order.PAYMENT_METHOD_COD);
        order.setPaymentStatus(payStatus != null ? payStatus : Order.PAYMENT_STATUS_UNPAID);
        return order;
    }

    private Order mapStaffOrderSummaryRow(Object[] row) {
        Order order = mapOrderSummaryRow(row);
        order.setCustomerName((String) row[15]);
        order.setCustomerUsername((String) row[16]);
        order.setCustomerPhone((String) row[17]);
        order.setStaffName((String) row[18]);
        return order;
    }

    private OrderDetail mapOrderDetailRow(Object[] row) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderDetailId(((Number) row[0]).intValue());
        detail.setOrderId(((Number) row[1]).intValue());
        int productId = ((Number) row[2]).intValue();
        detail.setProductId(productId);
        detail.setQuantity(row[3] instanceof Number ? ((Number) row[3]).intValue() : 0);
        detail.setUnitPrice(toBigDecimal(row[4]));
        String productName = trimToNull((String) row[5]);
        detail.setProductName(productName != null ? productName : "Sản phẩm #" + productId);
        detail.setCategoryName(trimToNull((String) row[6]));
        detail.setProductImageUrl(trimToNull((String) row[7]));
        return detail;
    }

    private String trimToNull(String val) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Integer toNullableInteger(Object val) {
        if (val == null) {
            return null;
        }
        return ((Number) val).intValue();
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

    private LocalDateTime toLocalDateTime(Object val) {
        if (val == null) {
            return null;
        }
        if (val instanceof LocalDateTime) {
            return (LocalDateTime) val;
        }
        if (val instanceof Timestamp) {
            return ((Timestamp) val).toLocalDateTime();
        }
        return null;
    }
}
