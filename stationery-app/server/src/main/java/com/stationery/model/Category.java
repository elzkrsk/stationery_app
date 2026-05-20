package com.stationery.model;

/**
 * Категория товаров. Наследует Entity.
 */
public class Category extends Entity {
    private static final long serialVersionUID = 1L;

    private String name;
    private String info;

    public Category() {}

    public Category(int id, String name, String info) {
        super(id);
        this.name = name;
        this.info = info;
    }

    public Category(String name, String info) {
        this.name = name;
        this.info = info;
    }

    @Override
    public String getDisplayName() { return name; }

    public String getName()            { return name; }
    public void   setName(String n)    { this.name = n; }
    public String getInfo()            { return info; }
    public void   setInfo(String i)    { this.info = i; }
}
