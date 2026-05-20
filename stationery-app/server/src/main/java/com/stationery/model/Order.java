package com.stationery.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Заказ (чек). Наследует Entity.
 */
public class Order extends Entity {
    private static final long serialVersionUID = 1L;

    private int        customerId;
    private String     customerName;
    private LocalDate  orderDate;
    private BigDecimal total;
    private List<OrderItem> items = new ArrayList<>();

    public Order() {}

    public Order(int id, int customerId, String customerName, LocalDate orderDate, BigDecimal total) {
        super(id);
        this.customerId   = customerId;
        this.customerName = customerName;
        this.orderDate    = orderDate;
        this.total        = total;
    }

    public Order(int customerId, LocalDate orderDate) {
        this.customerId = customerId;
        this.orderDate  = orderDate;
        this.total      = BigDecimal.ZERO;
    }

    /** Пересчитать итог по позициям */
    public void recalculateTotal() {
        this.total = items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public String getDisplayName() { return "Заказ #" + id + " от " + orderDate; }

    public int        getCustomerId()              { return customerId; }
    public void       setCustomerId(int id)        { this.customerId = id; }
    public String     getCustomerName()            { return customerName; }
    public void       setCustomerName(String n)    { this.customerName = n; }
    public LocalDate  getOrderDate()               { return orderDate; }
    public void       setOrderDate(LocalDate d)    { this.orderDate = d; }
    public BigDecimal getTotal()                   { return total; }
    public void       setTotal(BigDecimal t)       { this.total = t; }
    public List<OrderItem> getItems()              { return items; }
    public void       setItems(List<OrderItem> i)  { this.items = i; }
}
