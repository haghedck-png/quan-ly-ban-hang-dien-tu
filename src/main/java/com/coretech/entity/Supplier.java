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

// Entity ánh xạ bảng Suppliers (nhà cung cấp)
@Entity
@Table(name = "Suppliers")
public class Supplier implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "supplier_id")
    private int supplierId;

    @Column(name = "supplier_name", nullable = false, length = 150)
    private String supplierName;

    @Column(name = "contact_info", length = 255)
    private String contactInfo;

    @Column(name = "debt_amount", nullable = false, precision = 14, scale = 0)
    private BigDecimal debtAmount = BigDecimal.ZERO;

    @Transient
    private long receiptCount;

    public Supplier() {
    }

    public Supplier(int supplierId, String supplierName, String contactInfo, BigDecimal debtAmount) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.contactInfo = contactInfo;
        this.debtAmount = debtAmount != null ? debtAmount : BigDecimal.ZERO;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public void setContactInfo(String contactInfo) {
        this.contactInfo = contactInfo;
    }

    public BigDecimal getDebtAmount() {
        return debtAmount;
    }

    public void setDebtAmount(BigDecimal debtAmount) {
        this.debtAmount = debtAmount != null ? debtAmount : BigDecimal.ZERO;
    }

    public long getReceiptCount() {
        return receiptCount;
    }

    public void setReceiptCount(long receiptCount) {
        this.receiptCount = receiptCount;
    }
}
