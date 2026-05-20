package com.stationery.service;

import com.stationery.model.User;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**
 * Менеджер сессий — хранит активные токены после логина.
 * Паттерн: Singleton.
 * Thread-safe: использует ConcurrentHashMap.
 */
public final class SessionManager {
    private static final Logger log = (Logger) LogManager.getLogger();
    private static final SessionManager INSTANCE = new SessionManager();

    // token → User
    private final Map<String, User> sessions = new ConcurrentHashMap<>();

    private SessionManager() {}

    public static SessionManager getInstance() { return INSTANCE; }

    /** Создать сессию для пользователя, вернуть токен */
    public String createSession(User user) {
        // Удалить старые сессии этого пользователя
        sessions.entrySet().removeIf(e -> e.getValue().getId() == user.getId());
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.withoutPassword());
        log.info("Создана сессия для: " + user.getUsername());
        return token;
    }

    /** Получить пользователя по токену */
    public User getUser(String token) {
        if (token == null) return null;
        return sessions.get(token);
    }

    /** Проверить токен */
    public boolean isValid(String token) {
        return token != null && sessions.containsKey(token);
    }

    /** Удалить сессию (logout) */
    public void invalidate(String token) {
        User u = sessions.remove(token);
        if (u != null) log.info("Сессия завершена: " + u.getUsername());
    }

    public int activeCount() { return sessions.size(); }
}
