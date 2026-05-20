package com.stationery.model;

/**
 * Пользователь системы. Наследует Entity.
 * Роли: ADMIN, EMPLOYEE, GUEST.
 */
public class User extends Entity {
    private static final long serialVersionUID = 1L;

    public enum Role { ADMIN, EMPLOYEE, GUEST }

    private String  username;
    private String  passwordHash; // не передаётся клиенту (null в ответах)
    private String  fullName;
    private Role    role;
    private boolean active;

    public User() {}

    public User(int id, String username, String fullName, Role role, boolean active) {
        super(id);
        this.username = username;
        this.fullName = fullName;
        this.role     = role;
        this.active   = active;
    }

    public User(String username, String passwordHash, String fullName, Role role) {
        this.username     = username;
        this.passwordHash = passwordHash;
        this.fullName     = fullName;
        this.role         = role;
        this.active       = true;
    }

    /** Проверка прав: роль >= минимальной */
    public boolean hasRole(Role required) {
        return this.role == Role.ADMIN
                || (this.role == Role.EMPLOYEE && required == Role.EMPLOYEE)
                || required == Role.GUEST;
    }

    @Override
    public String getDisplayName() { return fullName + " [" + role + "]"; }

    public String  getUsername()               { return username; }
    public void    setUsername(String u)       { this.username = u; }
    public String  getPasswordHash()           { return passwordHash; }
    public void    setPasswordHash(String h)   { this.passwordHash = h; }
    public String  getFullName()               { return fullName; }
    public void    setFullName(String n)       { this.fullName = n; }
    public Role    getRole()                   { return role; }
    public void    setRole(Role r)             { this.role = r; }
    public boolean isActive()                  { return active; }
    public void    setActive(boolean a)        { this.active = a; }

    /** Вернуть копию без хеша пароля (для отправки клиенту) */
    public User withoutPassword() {
        return new User(id, username, fullName, role, active);
    }
}
