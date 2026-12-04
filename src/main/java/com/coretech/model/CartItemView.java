package com.coretech.model;

import com.coretech.entity.Product;

import java.io.Serializable;
import java.math.BigDecimal;

// View-model gọn chứa sản phẩm nạp tươi từ DB, số lượng trong giỏ và thành tiền từng dòng
public class CartItemView implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Product product;
    private final int quantity;
    private final BigDecimal lineTotal;

    public CartItemView(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
        BigDecimal unitPrice = (product != null && product.getPrice() != null)
                ? product.getPrice()
                : BigDecimal.ZERO;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(Math.max(0, quantity)));
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
