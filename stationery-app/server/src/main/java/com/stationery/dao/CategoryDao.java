package com.stationery.dao;

import com.stationery.model.Category;
import com.stationery.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDao implements GenericDao<Category, Integer> {

    @Override
    public List<Category> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM categories ORDER BY name")) {
            List<Category> list = new ArrayList<>();
            while (rs.next())
                list.add(new Category(rs.getInt("category_id"), rs.getString("name"), rs.getString("info")));
            return list;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Optional<Category> findById(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM categories WHERE category_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                    ? Optional.of(new Category(rs.getInt("category_id"), rs.getString("name"), rs.getString("info")))
                    : Optional.empty();
            }
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Category save(Category c) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO categories (name, info) VALUES (?,?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getName()); ps.setString(2, c.getInfo());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { if (k.next()) c.setId(k.getInt(1)); }
            return c;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void update(Category c) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE categories SET name=?, info=? WHERE category_id=?")) {
            ps.setString(1, c.getName()); ps.setString(2, c.getInfo()); ps.setInt(3, c.getId());
            ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM categories WHERE category_id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }
}
