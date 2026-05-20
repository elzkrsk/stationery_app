package com.stationery.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**
 * Простой пул соединений с MySQL.
 * Паттерн: Singleton + Object Pool.
 */
public final class ConnectionPool {
    private static final Logger log = (Logger) LogManager.getLogger();
    private static volatile ConnectionPool instance;

    private final BlockingQueue<Connection> pool;
    private final String url;
    private final String user;
    private final String password;

    private ConnectionPool() throws SQLException {
        ServerConfig cfg = ServerConfig.getInstance();
        this.url      = cfg.getJdbcUrl();
        this.user     = cfg.getDbUser();
        this.password = cfg.getDbPassword();
        int size      = cfg.getDbPoolSize();

        pool = new ArrayBlockingQueue<>(size);
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC Driver не найден", e);
        }
        for (int i = 0; i < size; i++) {
            pool.offer(createConnection());
        }
        log.info("Пул соединений создан: " + size + " подключений");
    }

    public static ConnectionPool getInstance() throws SQLException {
        if (instance == null) {
            synchronized (ConnectionPool.class) {
                if (instance == null) instance = new ConnectionPool();
            }
        }
        return instance;
    }

    private Connection createConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Взять соединение из пула (блокирует, если пул пуст) */
    public Connection getConnection() throws SQLException {
        try {
            Connection conn = pool.take();
            if (!conn.isValid(2)) {
                log.warn("Соединение невалидно — пересоздаём");
                conn = createConnection();
            }
            return conn;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Прервано ожидание соединения из пула", e);
        }
    }

    /** Вернуть соединение в пул */
    public void releaseConnection(Connection conn) {
        if (conn != null) pool.offer(conn);
    }

    /** Закрыть все соединения */
    public void shutdown() {
        for (Connection c : pool) {
            try { c.close(); } catch (SQLException ignored) {}
        }
        log.info("Пул соединений закрыт");
    }
}
