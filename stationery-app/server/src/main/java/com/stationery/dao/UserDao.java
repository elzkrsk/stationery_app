package com.stationery.dao;

import com.stationery.model.User;
import com.stationery.util.ConnectionPool;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO пользователей системы.
 */
public class UserDao implements GenericDao<User, Integer> {

    private static final String SELECT_ALL =
        "SELECT user_id, username, password, full_name, role, active FROM users";

    @Override
    public List<User> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SELECT_ALL + " ORDER BY full_name")) {
            List<User> list = new ArrayList<>();
            while (rs.next()) list.add(map(rs));
            return list;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Optional<User> findById(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ALL + " WHERE user_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } finally { pool.releaseConnection(conn); }
    }

    /** Найти по имени пользователя (для логина) */
    public Optional<User> findByUsername(String username) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ALL + " WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public User save(User u) throws SQLException {
        String sql = "INSERT INTO users (username, password, full_name, role, active) VALUES (?,?,?,?,?)";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getPasswordHash());
            ps.setString(3, u.getFullName());
            ps.setString(4, u.getRole().name());
            ps.setBoolean(5, u.isActive());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { if (k.next()) u.setId(k.getInt(1)); }
            return u;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void update(User u) throws SQLException {
        String sql = "UPDATE users SET username=?, full_name=?, role=?, active=? WHERE user_id=?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getFullName());
            ps.setString(3, u.getRole().name());
            ps.setBoolean(4, u.isActive());
            ps.setInt(5, u.getId());
            ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    public void updatePassword(int userId, String newHash) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET password=? WHERE user_id=?")) {
            ps.setString(1, newHash); ps.setInt(2, userId); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET active=? WHERE user_id=?")) {
            ps.setBoolean(1, active); ps.setInt(2, userId); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id=?")) {
            ps.setInt(1, id); ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("user_id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password"));
        u.setFullName(rs.getString("full_name"));
        u.setRole(User.Role.valueOf(rs.getString("role")));
        u.setActive(rs.getBoolean("active"));
        return u;
    }
}
