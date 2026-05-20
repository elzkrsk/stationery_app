package com.stationery.model;

/**
 * Покупатель. Наследует Entity.
 */
public class Customer extends Entity {
    private static final long serialVersionUID = 1L;

    private String fullName;
    private String phone;
    private String email;
    private String address;

    public Customer() {}

    public Customer(int id, String fullName, String phone, String email, String address) {
        super(id);
        this.fullName = fullName;
        this.phone    = phone;
        this.email    = email;
        this.address  = address;
    }

    public Customer(String fullName, String phone, String email, String address) {
        this.fullName = fullName;
        this.phone    = phone;
        this.email    = email;
        this.address  = address;
    }

    @Override
    public String getDisplayName() { return fullName; }

    public String getFullName()              { return fullName; }
    public void   setFullName(String n)      { this.fullName = n; }
    public String getPhone()                 { return phone; }
    public void   setPhone(String p)         { this.phone = p; }
    public String getEmail()                 { return email; }
    public void   setEmail(String e)         { this.email = e; }
    public String getAddress()               { return address; }
    public void   setAddress(String a)       { this.address = a; }
}
