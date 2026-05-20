package com.stationery.dao;

import com.stationery.model.Order;
import com.stationery.model.OrderItem;
import com.stationery.util.ConnectionPool;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO заказов. Создание заказа выполняется в транзакции:
 * вставка в orders + order_items + уменьшение stock в products.
 */
public class OrderDao implements GenericDao<Order, Integer> {

    private static final String SELECT_ORDERS =
        "SELECT o.order_id, o.customer_id, c.full_name, o.order_date, o.total " +
        "FROM orders o LEFT JOIN customers c ON o.customer_id = c.customer_id";

    @Override
    public List<Order> findAll() throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(SELECT_ORDERS + " ORDER BY o.order_date DESC")) {
            List<Order> list = new ArrayList<>();
            while (rs.next()) list.add(mapOrder(rs));
            return list;
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public Optional<Order> findById(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_ORDERS + " WHERE o.order_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Order order = mapOrder(rs);
                order.setItems(findItemsByOrderId(id));
                return Optional.of(order);
            }
        } finally { pool.releaseConnection(conn); }
    }

    public List<OrderItem> findItemsByOrderId(int orderId) throws SQLException {
        String sql =
            "SELECT oi.item_id, oi.order_id, oi.product_id, p.name AS pname, oi.quantity, oi.price " +
            "FROM order_items oi LEFT JOIN products p ON oi.product_id = p.product_id " +
            "WHERE oi.order_id = ?";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                List<OrderItem> items = new ArrayList<>();
                while (rs.next())
                    items.add(new OrderItem(rs.getInt("item_id"), rs.getInt("order_id"),
                            rs.getInt("product_id"), rs.getString("pname"),
                            rs.getInt("quantity"), rs.getBigDecimal("price")));
                return items;
            }
        } finally { pool.releaseConnection(conn); }
    }

    /**
     * Создать заказ в транзакции:
     * 1. INSERT INTO orders
     * 2. INSERT INTO order_items (для каждой позиции)
     * 3. UPDATE products SET stock = stock - qty (для каждой позиции)
     */
    @Override
    public Order save(Order order) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        conn.setAutoCommit(false);
        try {
            // 1. Вставить заказ
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO orders (customer_id, order_date, total) VALUES (?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, order.getCustomerId());
                ps.setDate(2, Date.valueOf(order.getOrderDate()));
                ps.setBigDecimal(3, order.getTotal());
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) {
                    if (k.next()) order.setId(k.getInt(1));
                }
            }

            // 2. Вставить позиции + 3. Уменьшить остатки
            for (OrderItem item : order.getItems()) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?,?,?,?)")) {
                    ps.setInt(1, order.getId());
                    ps.setInt(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    ps.setBigDecimal(4, item.getPrice());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?")) {
                    ps.setInt(1, item.getQuantity());
                    ps.setInt(2, item.getProductId());
                    ps.setInt(3, item.getQuantity());
                    int rows = ps.executeUpdate();
                    if (rows == 0) throw new SQLException("Недостаточно товара на складе (product_id=" + item.getProductId() + ")");
                }
            }

            conn.commit();
            return order;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
            pool.releaseConnection(conn);
        }
    }

    @Override
    public void update(Order order) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE orders SET customer_id=?, order_date=?, total=? WHERE order_id=?")) {
            ps.setInt(1, order.getCustomerId());
            ps.setDate(2, Date.valueOf(order.getOrderDate()));
            ps.setBigDecimal(3, order.getTotal());
            ps.setInt(4, order.getId());
            ps.executeUpdate();
        } finally { pool.releaseConnection(conn); }
    }

    @Override
    public void delete(Integer id) throws SQLException {
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        conn.setAutoCommit(false);
        try {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM order_items WHERE order_id=?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM orders WHERE order_id=?")) {
                ps.setInt(1, id); ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException e) { conn.rollback(); throw e; }
        finally { conn.setAutoCommit(true); pool.releaseConnection(conn); }
    }

    /** Отчёт по продажам: суммарная выручка за период */
    public List<Object[]> getSalesReport(LocalDate from, LocalDate to) throws SQLException {
        String sql =
            "SELECT p.name, SUM(oi.quantity) AS qty, SUM(oi.quantity * oi.price) AS revenue " +
            "FROM order_items oi " +
            "JOIN orders o ON oi.order_id = o.order_id " +
            "JOIN products p ON oi.product_id = p.product_id " +
            "WHERE o.order_date BETWEEN ? AND ? " +
            "GROUP BY p.product_id, p.name ORDER BY revenue DESC";
        ConnectionPool pool = ConnectionPool.getInstance();
        Connection conn = pool.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                List<Object[]> rows = new ArrayList<>();
                while (rs.next())
                    rows.add(new Object[]{rs.getString("name"), rs.getInt("qty"), rs.getBigDecimal("revenue")});
                return rows;
            }
        } finally { pool.releaseConnection(conn); }
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        return new Order(
            rs.getInt("order_id"),
            rs.getInt("customer_id"),
            rs.getString("full_name"),
            rs.getDate("order_date").toLocalDate(),
            rs.getBigDecimal("total")
        );
    }
}
