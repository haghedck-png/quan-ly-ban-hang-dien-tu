package com.coretech.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Entity ánh xạ bảng Orders kèm thông tin tổng hợp và danh sách chi tiết đơn hàng
@Entity
@Table(name = "Orders")
public class Order implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String CHANNEL_ONLINE = "ONLINE";
    public static final String CHANNEL_POS = "POS";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_PENDING_APPROVAL = "PENDING_APPROVAL";
    public static final String STATUS_CONFIRMED = "CONFIRMED";
    public static final String STATUS_SHIPPING = "SHIPPING";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    public static final String PAYMENT_METHOD_COD = "COD";
    public static final String PAYMENT_METHOD_BANK_TRANSFER = "BANK_TRANSFER";

    public static final String PAYMENT_STATUS_UNPAID = "UNPAID";
    public static final String PAYMENT_STATUS_PAID = "PAID";

    // Ngưỡng đơn lớn tự động chuyển trạng thái chờ Admin duyệt
    public static final BigDecimal APPROVAL_THRESHOLD = new BigDecimal("50000000");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private int orderId;

    @Column(name = "customer_id", nullable = false)
    private int customerId;

    @Column(name = "staff_id")
    private Integer staffId;

    @Column(name = "promo_id")
    private Integer promoId;

    @Column(name = "order_channel", nullable = false, length = 10)
    private String orderChannel = CHANNEL_ONLINE;

    @Column(name = "status", nullable = false, length = 20)
    private String status = STATUS_PENDING;

    @Column(name = "shipping_address", nullable = false, length = 255)
    private String shippingAddress;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod = PAYMENT_METHOD_COD;

    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus = PAYMENT_STATUS_UNPAID;

    // Quan hệ chỉ đọc sang Users phục vụ JPQL, không xung đột cột customer_id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", insertable = false, updatable = false)
    private User customer;

    // Thuộc tính phụ được nạp sẵn trong OrderDAO để tránh LazyInitializationException
    @Transient
    private List<OrderDetail> items = new ArrayList<>();

    @Transient
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Transient
    private int totalQuantity;

    @Transient
    private String promoCode;

    @Transient
    private String promoDiscountType;

    @Transient
    private BigDecimal promoDiscountValue;

    @Transient
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Transient
    private BigDecimal finalAmount;

    // Thông tin khách hàng & nhân viên xử lý nạp sẵn cho khu vực Sales/Admin
    @Transient
    private String customerName;

    @Transient
    private String customerUsername;

    @Transient
    private String customerPhone;

    @Transient
    private String staffName;

    public Order() {
    }

    public Order(int orderId, int customerId, Integer staffId, Integer promoId,
                 String orderChannel, String status, String shippingAddress, LocalDateTime createdDate) {
        this.orderId = orderId;
        this.customerId = customerId;
        this.staffId = staffId;
        this.promoId = promoId;
        this.orderChannel = orderChannel;
        this.status = status;
        this.shippingAddress = shippingAddress;
        this.createdDate = createdDate;
    }

    // Kiểm tra đơn có đang ở trạng thái cho phép khách tự hủy hay không (chặn nếu đã thanh toán PAID)
    public boolean isCancellableByCustomer() {
        return (STATUS_PENDING.equals(status) || STATUS_PENDING_APPROVAL.equals(status))
                && !PAYMENT_STATUS_PAID.equals(paymentStatus);
    }

    // Kiểm tra đơn đã được thanh toán hay chưa
    public boolean isPaid() {
        return PAYMENT_STATUS_PAID.equals(paymentStatus);
    }

    // Kiểm tra đơn thanh toán bằng chuyển khoản ngân hàng
    public boolean isBankTransfer() {
        return PAYMENT_METHOD_BANK_TRANSFER.equals(paymentMethod);
    }

    // Kiểm tra nhân viên có thể bấm xác nhận thanh toán hay không (UNPAID và chưa hủy)
    public boolean isPaymentConfirmable() {
        return PAYMENT_STATUS_UNPAID.equals(paymentStatus) && !STATUS_CANCELLED.equals(status);
    }

    // Nội dung chuyển khoản chuẩn hóa gắn theo mã đơn hàng
    public String getTransferContent() {
        return "CORETECH-" + orderId;
    }

    // Kiểm tra đơn có đang ở trạng thái chờ Admin phê duyệt hay không
    public boolean isPendingApproval() {
        return STATUS_PENDING_APPROVAL.equals(status);
    }

    // Kiểm tra đơn đã kết thúc (không thể thay đổi trạng thái)
    public boolean isTerminalStatus() {
        return STATUS_COMPLETED.equals(status) || STATUS_CANCELLED.equals(status);
    }

    // Trạng thái kế tiếp hợp lệ theo quy trình xử lý chuẩn (cho nút đẩy bước nhanh)
    public String getNextForwardStatus() {
        if (STATUS_PENDING.equals(status)) {
            return STATUS_CONFIRMED;
        }
        if (STATUS_CONFIRMED.equals(status)) {
            return STATUS_SHIPPING;
        }
        if (STATUS_SHIPPING.equals(status)) {
            return STATUS_COMPLETED;
        }
        return null;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public Integer getStaffId() {
        return staffId;
    }

    public void setStaffId(Integer staffId) {
        this.staffId = staffId;
    }

    public Integer getPromoId() {
        return promoId;
    }

    public void setPromoId(Integer promoId) {
        this.promoId = promoId;
    }

    public String getOrderChannel() {
        return orderChannel;
    }

    public void setOrderChannel(String orderChannel) {
        this.orderChannel = orderChannel;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public List<OrderDetail> getItems() {
        return items;
    }

    public void setItems(List<OrderDetail> items) {
        this.items = (items != null) ? items : new ArrayList<>();
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = (totalAmount != null) ? totalAmount : BigDecimal.ZERO;
    }

    public int getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(int totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public void setPromoCode(String promoCode) {
        this.promoCode = promoCode;
    }

    public String getPromoDiscountType() {
        return promoDiscountType;
    }

    public void setPromoDiscountType(String promoDiscountType) {
        this.promoDiscountType = promoDiscountType;
    }

    public BigDecimal getPromoDiscountValue() {
        return promoDiscountValue;
    }

    public void setPromoDiscountValue(BigDecimal promoDiscountValue) {
        this.promoDiscountValue = promoDiscountValue;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        this.discountAmount = (discountAmount != null && discountAmount.compareTo(BigDecimal.ZERO) > 0)
                ? discountAmount
                : BigDecimal.ZERO;
    }

    public BigDecimal getFinalAmount() {
        if (finalAmount != null) {
            return finalAmount;
        }
        BigDecimal base = (totalAmount != null) ? totalAmount : BigDecimal.ZERO;
        BigDecimal disc = (discountAmount != null) ? discountAmount : BigDecimal.ZERO;
        BigDecimal computed = base.subtract(disc);
        return computed.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : computed;
    }

    public void setFinalAmount(BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }

    public boolean isHasDiscount() {
        return discountAmount != null && discountAmount.compareTo(BigDecimal.ZERO) > 0;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerUsername() {
        return customerUsername;
    }

    public void setCustomerUsername(String customerUsername) {
        this.customerUsername = customerUsername;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }
}
