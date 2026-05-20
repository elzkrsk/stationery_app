package com.stationery.dao;

import com.stationery.model.Product;
import com.stationery.util.ConnectionPool;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO для работы с таблицей products.
 * Демонстрирует: инкапсуляцию SQL, обработку исключений, перегрузку методов.
 */
public class ProductDao implements GenericDao<Product, Integer> {

    private static final String SELECT_ALL =
        "SELECT p.product_id, p.name, p.category_id, c.name AS cat_name, " +
        "p.supplier_id, s.name AS sup_name, p.price, p.stock " +
        "FROM products p " +
        "LEFT JOIN categories c ON p.category_id = c.category_id " +
        "LEFT JOIN suppliers  s ON p.supplier_id  = s.supplier_id";

    @Override
    public List<Product> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SELECT_ALL)) {
            List<Product> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        } finally {
            pool.releaseConnection(conn);
        }
    }

    @Override
    public Optional<Product> findById(Integer id) throws SQLException {
        String sql = SELECT_ALL + " WHERE p.product_id = ?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } finally {
            pool.releaseConnection(conn);
        }
    }

    /** Поиск по названию (LIKE) */
    public List<Product> findByName(String keyword) throws SQLException {
        String sql = SELECT_ALL + " WHERE p.name LIKE ?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        } finally {
            pool.releaseConnection(conn);
        }
    }

    /** Перегрузка: поиск по категории */
    public List<Product> findByCategory(int categoryId) throws SQLException {
        String sql = SELECT_ALL + " WHERE p.category_id = ?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        } finally {
            pool.releaseConnection(conn);
        }
    }

    /** Товары с низким остатком */
    public List<Product> findLowStock(int threshold) throws SQLException {
        String sql = SELECT_ALL + " WHERE p.stock < ?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                List<Product> list = new ArrayList<>();
                while (rs.next()) list.add(map(rs));
                return list;
            }
        } finally {
            pool.releaseConnection(conn);
        }
    }

    @Override
    public Product save(Product p) throws SQLException {
        String sql = "INSERT INTO products (name, category_id, supplier_id, price, stock) VALUES (?,?,?,?,?)";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setInt(2, p.getCategoryId());
            ps.setInt(3, p.getSupplierId());
            ps.setBigDecimal(4, p.getPrice());
            ps.setInt(5, p.getStock());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) p.setId(keys.getInt(1));
            }
            return p;
        } finally {
            pool.releaseConnection(conn);
        }
    }

    @Override
    public void update(Product p) throws SQLException {
        String sql = "UPDATE products SET name=?, category_id=?, supplier_id=?, price=?, stock=? WHERE product_id=?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setInt(2, p.getCategoryId());
            ps.setInt(3, p.getSupplierId());
            ps.setBigDecimal(4, p.getPrice());
            ps.setInt(5, p.getStock());
            ps.setInt(6, p.getId());
            ps.executeUpdate();
        } finally {
            pool.releaseConnection(conn);
        }
    }

    /** Обновить только остаток */
    public void updateStock(int productId, int newStock) throws SQLException {
        String sql = "UPDATE products SET stock=? WHERE product_id=?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newStock);
            ps.setInt(2, productId);
            ps.executeUpdate();
        } finally {
            pool.releaseConnection(conn);
        }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM products WHERE product_id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } finally {
            pool.releaseConnection(conn);
        }
    }

    private Product map(ResultSet rs) throws SQLException {
        return new Product(
            rs.getInt("product_id"),
            rs.getString("name"),
            rs.getInt("category_id"),
            rs.getString("cat_name"),
            rs.getInt("supplier_id"),
            rs.getString("sup_name"),
            rs.getBigDecimal("price"),
            rs.getInt("stock")
        );
    }
}
