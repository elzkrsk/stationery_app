package com.stationery.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Абстрактный базовый класс для всех сущностей домена.
 * Реализует Serializable для передачи по сети.
 * Иерархия: Entity → Category, Supplier, Product, Customer, Order, OrderItem, User
 */
public abstract class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    protected int id;

    protected Entity() {}
    protected Entity(int id) { this.id = id; }

    public int getId()           { return id; }
    public void setId(int id)    { this.id = id; }

    /**
     * Абстрактный метод — каждая сущность должна вернуть своё «имя»
     * для отображения в UI (перегрузка через переопределение).
     */
    public abstract String getDisplayName();

    /** Переопределение equals по id */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Entity)) return false;
        Entity entity = (Entity) o;
        return id == entity.id && this.getClass() == entity.getClass();
    }

    @Override
    public int hashCode() { return Objects.hash(id, getClass()); }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{id=" + id + ", name=" + getDisplayName() + "}";
    }
}
