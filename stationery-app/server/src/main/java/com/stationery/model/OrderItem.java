package com.stationery.model;

import java.math.BigDecimal;

/**
 * Позиция заказа. Наследует Entity.
 */
public class OrderItem extends Entity {
    private static final long serialVersionUID = 1L;

    private int        orderId;
    private int        productId;
    private String     productName;
    private int        quantity;
    private BigDecimal price; // цена на момент продажи

    public OrderItem() {}

    public OrderItem(int id, int orderId, int productId, String productName,
                     int quantity, BigDecimal price) {
        super(id);
        this.orderId     = orderId;
        this.productId   = productId;
        this.productName = productName;
        this.quantity    = quantity;
        this.price       = price;
    }

    public OrderItem(int orderId, int productId, int quantity, BigDecimal price) {
        this.orderId   = orderId;
        this.productId = productId;
        this.quantity  = quantity;
        this.price     = price;
    }

    /** Сумма по позиции */
    public BigDecimal getSubtotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public String getDisplayName() { return productName + " x" + quantity; }

    public int        getOrderId()               { return orderId; }
    public void       setOrderId(int id)         { this.orderId = id; }
    public int        getProductId()             { return productId; }
    public void       setProductId(int id)       { this.productId = id; }
    public String     getProductName()           { return productName; }
    public void       setProductName(String n)   { this.productName = n; }
    public int        getQuantity()              { return quantity; }
    public void       setQuantity(int q)         { this.quantity = q; }
    public BigDecimal getPrice()                 { return price; }
    public void       setPrice(BigDecimal p)     { this.price = p; }
}
