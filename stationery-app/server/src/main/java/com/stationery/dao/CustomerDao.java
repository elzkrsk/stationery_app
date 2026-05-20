package com.stationery.dao;

import com.stationery.model.Customer;
import com.stationery.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao implements GenericDao<Customer, Integer> {

    @Override
    public List<Customer> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM customers ORDER BY full_name")) {
            List<Customer> list = new ArrayList<>();
            while (rs.next())
                list.add(new Customer(rs.getInt("customer_id"), rs.getString("full_name"),
                        rs.getString("phone"), rs.getString("email"), rs.getString("address")));
            return list;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Optional<Customer> findById(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM customers WHERE customer_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                    ? Optional.of(new Customer(rs.getInt("customer_id"), rs.getString("full_name"),
                        rs.getString("phone"), rs.getString("email"), rs.getString("address")))
                    : Optional.empty();
            }
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Customer save(Customer c) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO customers (full_name, phone, email, address) VALUES (?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getFullName()); ps.setString(2, c.getPhone());
            ps.setString(3, c.getEmail()); ps.setString(4, c.getAddress());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { if (k.next()) c.setId(k.getInt(1)); }
            return c;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void update(Customer c) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE customers SET full_name=?, phone=?, email=?, address=? WHERE customer_id=?")) {
            ps.setString(1, c.getFullName()); ps.setString(2, c.getPhone());
            ps.setString(3, c.getEmail()); ps.setString(4, c.getAddress()); ps.setInt(5, c.getId());
            ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM customers WHERE customer_id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }
}
