package com.stationery.dao;

import com.stationery.model.Supplier;
import com.stationery.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierDao implements GenericDao<Supplier, Integer> {

    @Override
    public List<Supplier> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM suppliers ORDER BY name")) {
            List<Supplier> list = new ArrayList<>();
            while (rs.next())
                list.add(new Supplier(rs.getInt("supplier_id"), rs.getString("name"),
                        rs.getString("phone"), rs.getString("email"), rs.getString("address")));
            return list;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Optional<Supplier> findById(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM suppliers WHERE supplier_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                    ? Optional.of(new Supplier(rs.getInt("supplier_id"), rs.getString("name"),
                        rs.getString("phone"), rs.getString("email"), rs.getString("address")))
                    : Optional.empty();
            }
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Supplier save(Supplier s) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO suppliers (name, phone, email, address) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getName()); ps.setString(2, s.getPhone());
            ps.setString(3, s.getEmail()); ps.setString(4, s.getAddress());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { if (k.next()) s.setId(k.getInt(1)); }
            return s;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void update(Supplier s) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE suppliers SET name=?, phone=?, email=?, address=? WHERE supplier_id=?")) {
            ps.setString(1, s.getName()); ps.setString(2, s.getPhone());
            ps.setString(3, s.getEmail()); ps.setString(4, s.getAddress()); ps.setInt(5, s.getId());
            ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM suppliers WHERE supplier_id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }
}
