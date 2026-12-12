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

// Entity ánh xạ bảng Products kèm thông tin phụ phục vụ hiển thị và kiểm tra ràng buộc FK
@Entity
@Table(name = "Products")
public class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private int productId;

    @Column(name = "category_id", nullable = false)
    private int categoryId;

    @Column(name = "product_name", nullable = false, length = 200)
    private String productName;

    @Column(name = "specs", length = 500)
    private String specs;

    @Column(name = "price", nullable = false, precision = 12, scale = 0)
    private BigDecimal price;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "is_available", nullable = false)
    private boolean isAvailable = true;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    // Quan hệ chỉ đọc sang Categories phục vụ JPQL, không xung đột cột category_id
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", insertable = false, updatable = false)
    private Category category;

    // Thuộc tính phụ (không phải cột trong bảng Products) tránh LazyInitializationException ngoài DAO
    @Transient
    private String categoryName;

    @Transient
    private int orderDetailCount;

    @Transient
    private int reviewCount;

    @Transient
    private int stockReceiptDetailCount;

    public Product() {
    }

    public Product(int productId, int categoryId, String productName, String specs,
                   BigDecimal price, int stockQuantity, boolean isAvailable) {
        this.productId = productId;
        this.categoryId = categoryId;
        this.productName = productName;
        this.specs = specs;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.isAvailable = isAvailable;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getSpecs() {
        return specs;
    }

    public void setSpecs(String specs) {
        this.specs = specs;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean isAvailable) {
        this.isAvailable = isAvailable;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getOrderDetailCount() {
        return orderDetailCount;
    }

    public void setOrderDetailCount(int orderDetailCount) {
        this.orderDetailCount = orderDetailCount;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public int getStockReceiptDetailCount() {
        return stockReceiptDetailCount;
    }

    public void setStockReceiptDetailCount(int stockReceiptDetailCount) {
        this.stockReceiptDetailCount = stockReceiptDetailCount;
    }
}
