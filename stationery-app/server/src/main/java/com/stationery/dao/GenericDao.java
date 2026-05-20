package com.stationery.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Абстрактный тип данных: Generic DAO интерфейс.
 * T — тип сущности, ID — тип первичного ключа.
 */
public interface GenericDao<T, ID> {
    List<T>     findAll()             throws SQLException;
    Optional<T> findById(ID id)       throws SQLException;
    T           save(T entity)        throws SQLException; // INSERT
    void        update(T entity)      throws SQLException; // UPDATE
    void        delete(ID id)         throws SQLException; // DELETE
}
