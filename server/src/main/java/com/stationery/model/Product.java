package com.stationery.model;

import java.math.BigDecimal;

/**
 * Товар магазина. Наследует Entity.
 * Демонстрирует инкапсуляцию: поле stock изменяется только через методы.
 */
public class Product extends Entity {
    private static final long serialVersionUID = 1L;

    private String     name;
    private int        categoryId;
    private String     categoryName; // денормализовано для удобства UI
    private int        supplierId;
    private String     supplierName;
    private BigDecimal price;
    private int        stock;

    public Product() {}

    public Product(int id, String name, int categoryId, String categoryName,
                   int supplierId, String supplierName, BigDecimal price, int stock) {
        super(id);
        this.name         = name;
        this.categoryId   = categoryId;
        this.categoryName = categoryName;
        this.supplierId   = supplierId;
        this.supplierName = supplierName;
        this.price        = price;
        this.stock        = stock;
    }

    // Перегрузка конструктора (overloading) — без денормализованных полей
    public Product(String name, int categoryId, int supplierId, BigDecimal price, int stock) {
        this.name       = name;
        this.categoryId = categoryId;
        this.supplierId = supplierId;
        this.price      = price;
        this.stock      = stock;
    }

    @Override
    public String getDisplayName() { return name; }

    /** Уменьшить остаток (вызывается при продаже) */
    public void decreaseStock(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Количество должно быть положительным");
        if (quantity > stock) throw new IllegalStateException("Недостаточно товара на складе: " + name);
        this.stock -= quantity;
    }

    /** Увеличить остаток (вызывается при поставке) */
    public void increaseStock(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Количество должно быть положительным");
        this.stock += quantity;
    }

    public boolean isLowStock(int threshold) { return stock < threshold; }

    // Геттеры / сеттеры
    public String     getName()                    { return name; }
    public void       setName(String n)            { this.name = n; }
    public int        getCategoryId()              { return categoryId; }
    public void       setCategoryId(int id)        { this.categoryId = id; }
    public String     getCategoryName()            { return categoryName; }
    public void       setCategoryName(String n)    { this.categoryName = n; }
    public int        getSupplierId()              { return supplierId; }
    public void       setSupplierId(int id)        { this.supplierId = id; }
    public String     getSupplierName()            { return supplierName; }
    public void       setSupplierName(String n)    { this.supplierName = n; }
    public BigDecimal getPrice()                   { return price; }
    public void       setPrice(BigDecimal p)       { this.price = p; }
    public int        getStock()                   { return stock; }
    public void       setStock(int s)              { this.stock = s; }
}
