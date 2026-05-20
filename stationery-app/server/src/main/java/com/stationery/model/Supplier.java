package com.stationery.model;

/**
 * Поставщик товаров. Наследует Entity.
 */
public class Supplier extends Entity {
    private static final long serialVersionUID = 1L;

    private String name;
    private String phone;
    private String email;
    private String address;

    public Supplier() {}

    public Supplier(int id, String name, String phone, String email, String address) {
        super(id);
        this.name    = name;
        this.phone   = phone;
        this.email   = email;
        this.address = address;
    }

    public Supplier(String name, String phone, String email, String address) {
        this.name    = name;
        this.phone   = phone;
        this.email   = email;
        this.address = address;
    }

    @Override
    public String getDisplayName() { return name; }

    public String getName()              { return name; }
    public void   setName(String n)      { this.name = n; }
    public String getPhone()             { return phone; }
    public void   setPhone(String p)     { this.phone = p; }
    public String getEmail()             { return email; }
    public void   setEmail(String e)     { this.email = e; }
    public String getAddress()           { return address; }
    public void   setAddress(String a)   { this.address = a; }
}
