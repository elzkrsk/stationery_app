package com.stationery.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Утилита хеширования паролей (статические методы).
 */
public final class PasswordUtil {
    private PasswordUtil() {}

    /** SHA-256 хеш строки — возвращает hex */
    public static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(plain.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 недоступен", e);
        }
    }

    /** Проверка пароля */
    public static boolean verify(String plain, String hash) {
        return hash(plain).equalsIgnoreCase(hash);
    }
}
