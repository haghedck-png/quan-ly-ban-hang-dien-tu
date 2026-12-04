package com.coretech.dao;

import com.coretech.entity.Order;
import com.coretech.entity.OrderDetail;
import com.coretech.entity.Product;
import com.coretech.util.JPAUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

// DAO quản lý đơn hàng (Orders & OrderDetails) bằng JPA/Hibernate 6 với transaction nguyên tử và chống IDOR
public class OrderDAO {

    private static final int MAX_SHIPPING_ADDRESS_LENGTH = 255;

    private static final String SELECT_ORDER_SUMMARY_SQL =
            "SELECT o.order_id, o.customer_id, o.staff_id, o.promo_id, o.order_channel, "
          + "       o.status, o.shipping_address, o.created_date, pr.code AS promo_code, "
          + "       ISNULL((SELECT SUM(od.quantity * od.unit_price) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_amount, "
          + "       ISNULL((SELECT SUM(od.quantity) FROM OrderDetails od WHERE od.order_id = o.order_id), 0) AS total_quantity "
          + "FROM Orders o "
          + "LEFT JOIN Promotions pr ON o.promo_id = pr.promo_id ";

    private static final String SELECT_ORDER_DETAILS_SQL =
            "SELECT od.order_detail_id, od.order_id, od.product_id, od.quantity, od.unit_price, "
          + "       p.product_name, c.category_name "
          + "FROM OrderDetails od "
          + "LEFT JOIN Products p ON od.product_id = p.product_id "
          + "LEFT JOIN Categories c ON p.category_id = c.category_id "
          + "WHERE od.order_id = :orderId "
          + "ORDER BY od.order_detail_id ASC";

    // Ngoại lệ nghiệp vụ đơn hàng (giỏ rỗng, hết hàng, sản phẩm ngừng bán, dữ liệu không hợp lệ)
    public static class OrderBusinessException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public OrderBusinessException(String message) {
            super(message);
        }
    }

    // Đặt hàng nguyên tử trong 1 EntityTransaction: lấy giá thật từ DB, trừ tồn kho có điều kiện, lưu Orders + OrderDetails
    public int placeOrder(int userId, String shippingAddress, Map<Integer, Integer> productQuantities) {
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

            // Đơn từ 50.000.000 đ trở lên tự động chuyển PENDING_APPROVAL chờ Admin duyệt
            String initialStatus = (totalAmount.compareTo(Order.APPROVAL_THRESHOLD) >= 0)
                    ? Order.STATUS_PENDING_APPROVAL
                    : Order.STATUS_PENDING;

            Order order = new Order();
            order.setCustomerId(userId);
            order.setStaffId(null);
            order.setPromoId(null);
            order.setOrderChannel(Order.CHANNEL_ONLINE);
            order.setStatus(initialStatus);
            order.setShippingAddress(trimmedAddress);
            order.setCreatedDate(LocalDateTime.now().withNano(0));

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

            List<Object[]> detailRows = em.createNativeQuery(SELECT_ORDER_DETAILS_SQL)
                    .setParameter("orderId", orderId)
                    .getResultList();
            List<OrderDetail> items = new ArrayList<>(detailRows.size());
            for (Object[] row : detailRows) {
                items.add(mapOrderDetailRow(row));
            }
            order.setItems(items);
            return order;
        } finally {
            em.close();
        }
    }

    // Khách tự hủy đơn PENDING/PENDING_APPROVAL của chính mình và hoàn lại tồn kho nguyên tử (chống IDOR & hủy đúp)
    public boolean cancelOrderByCustomer(int orderId, int userId) {
        if (orderId <= 0 || userId <= 0) {
            return false;
        }

        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();

            // Cập nhật trạng thái có điều kiện nguyên tử TRƯỚC để khóa dòng đơn hàng và chặn hủy đúp
            int updatedRows = em.createQuery(
                            "UPDATE Order o SET o.status = :cancelled "
                          + "WHERE o.orderId = :orderId "
                          + "  AND o.customerId = :customerId "
                          + "  AND o.status IN (:pending, :pendingApproval)")
                    .setParameter("cancelled", Order.STATUS_CANCELLED)
                    .setParameter("orderId", orderId)
                    .setParameter("customerId", userId)
                    .setParameter("pending", Order.STATUS_PENDING)
                    .setParameter("pendingApproval", Order.STATUS_PENDING_APPROVAL)
                    .executeUpdate();

            if (updatedRows != 1) {
                tx.rollback();
                return false;
            }

            // Đọc chi tiết đơn theo thứ tự productId tăng dần và cộng hoàn lại tồn kho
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

    private Order mapOrderSummaryRow(Object[] row) {
        Order order = new Order();
        order.setOrderId(((Number) row[0]).intValue());
        order.setCustomerId(((Number) row[1]).intValue());
        order.setStaffId(toNullableInteger(row[2]));
        order.setPromoId(toNullableInteger(row[3]));
        order.setOrderChannel((String) row[4]);
        order.setStatus((String) row[5]);
        order.setShippingAddress((String) row[6]);
        order.setCreatedDate(toLocalDateTime(row[7]));
        order.setPromoCode((String) row[8]);
        order.setTotalAmount(toBigDecimal(row[9]));
        order.setTotalQuantity(row[10] instanceof Number ? ((Number) row[10]).intValue() : 0);
        return order;
    }

    private OrderDetail mapOrderDetailRow(Object[] row) {
        OrderDetail detail = new OrderDetail();
        detail.setOrderDetailId(((Number) row[0]).intValue());
        detail.setOrderId(((Number) row[1]).intValue());
        detail.setProductId(((Number) row[2]).intValue());
        detail.setQuantity(((Number) row[3]).intValue());
        detail.setUnitPrice(toBigDecimal(row[4]));
        detail.setProductName((String) row[5]);
        detail.setCategoryName((String) row[6]);
        return detail;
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
