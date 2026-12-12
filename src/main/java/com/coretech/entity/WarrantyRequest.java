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

// Entity ánh xạ chính xác bảng WarrantyRequests trong QLBHDTnew kèm thông tin hiển thị @Transient
@Entity
@Table(name = "WarrantyRequests")
public class WarrantyRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_WARRANTY = "WARRANTY";
    public static final String TYPE_RETURN_BASIC = "RETURN_BASIC";
    public static final String TYPE_RETURN_COMPLEX = "RETURN_COMPLEX";
    public static final String TYPE_RETURN = TYPE_RETURN_BASIC;

    public static final String STATUS_RECEIVED = "RECEIVED";
    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_DONE = "DONE";
    public static final String STATUS_RETURNED = "RETURNED";
    public static final String STATUS_REJECTED = "REJECTED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private int requestId;

    @Column(name = "order_detail_id", nullable = false)
    private int orderDetailId;

    @Column(name = "user_id", nullable = false)
    private int userId;

    @Column(name = "tech_staff_id")
    private Integer techStaffId;

    @Column(name = "request_type", nullable = false, length = 20)
    private String requestType = TYPE_WARRANTY;

    @Column(name = "issue_description", nullable = false, length = 500)
    private String issueDescription;

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    @Column(name = "status", nullable = false, length = 20)
    private String status = STATUS_RECEIVED;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    // Quan hệ chỉ đọc phục vụ truy vấn JPQL JOIN, không xung đột các cột FK nguyên thủy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_detail_id", insertable = false, updatable = false)
    private OrderDetail orderDetail;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tech_staff_id", insertable = false, updatable = false)
    private User techStaff;

    // Các trường @Transient được nạp đầy đủ trong WarrantyDAO trước khi đóng EntityManager
    @Transient
    private String customerName;

    @Transient
    private String customerUsername;

    @Transient
    private String customerPhone;

    @Transient
    private String techStaffName;

    @Transient
    private int productId;

    @Transient
    private String productName;

    @Transient
    private String productSpecs;

    @Transient
    private int orderId;

    @Transient
    private String orderStatus;

    @Transient
    private int quantity;

    @Transient
    private BigDecimal unitPrice = BigDecimal.ZERO;

    public WarrantyRequest() {
    }

    public WarrantyRequest(int requestId, int orderDetailId, int userId, Integer techStaffId,
                           String requestType, String issueDescription, String status,
                           LocalDateTime createdDate) {
        this.requestId = requestId;
        this.orderDetailId = orderDetailId;
        this.userId = userId;
        this.techStaffId = techStaffId;
        this.requestType = requestType;
        this.issueDescription = issueDescription;
        this.status = status;
        this.createdDate = createdDate;
    }

    // Trạng thái kết thúc không thể thay đổi thêm
    public boolean isTerminalStatus() {
        return STATUS_RETURNED.equals(status) || STATUS_REJECTED.equals(status);
    }

    // Thành tiền dòng sản phẩm trong đơn gốc
    public BigDecimal getLineTotal() {
        BigDecimal safePrice = (unitPrice != null) ? unitPrice : BigDecimal.ZERO;
        return safePrice.multiply(BigDecimal.valueOf(Math.max(0, quantity)));
    }

    public int getRequestId() {
        return requestId;
    }

    public void setRequestId(int requestId) {
        this.requestId = requestId;
    }

    public int getOrderDetailId() {
        return orderDetailId;
    }

    public void setOrderDetailId(int orderDetailId) {
        this.orderDetailId = orderDetailId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getTechStaffId() {
        return techStaffId;
    }

    public void setTechStaffId(Integer techStaffId) {
        this.techStaffId = techStaffId;
    }

    public String getRequestType() {
        return requestType;
    }

    public void setRequestType(String requestType) {
        this.requestType = requestType;
    }

    public String getIssueDescription() {
        return issueDescription;
    }

    public void setIssueDescription(String issueDescription) {
        this.issueDescription = issueDescription;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public void setResolutionNote(String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public OrderDetail getOrderDetail() {
        return orderDetail;
    }

    public void setOrderDetail(OrderDetail orderDetail) {
        this.orderDetail = orderDetail;
    }

    public User getCustomer() {
        return customer;
    }

    public void setCustomer(User customer) {
        this.customer = customer;
    }

    public User getTechStaff() {
        return techStaff;
    }

    public void setTechStaff(User techStaff) {
        this.techStaff = techStaff;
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

    public String getTechStaffName() {
        return techStaffName;
    }

    public void setTechStaffName(String techStaffName) {
        this.techStaffName = techStaffName;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductSpecs() {
        return productSpecs;
    }

    public void setProductSpecs(String productSpecs) {
        this.productSpecs = productSpecs;
    }

    public int getOrderId() {
        return orderId;
    }

    public void setOrderId(int orderId) {
        this.orderId = orderId;
    }

    public String getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(String orderStatus) {
        this.orderStatus = orderStatus;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = (unitPrice != null) ? unitPrice : BigDecimal.ZERO;
    }
}
