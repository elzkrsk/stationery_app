package com.stationery.util;

import java.io.*;
import java.util.Properties;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**К
 * Singleton конфигурации сервера.
 * Паттерн: Singleton.
 * Читает server.properties или аргументы командной строки.
 */
public final class ServerConfig {
    private static final Logger log = (Logger) LogManager.getLogger();
    private static volatile ServerConfig instance;

    private final Properties props = new Properties();

    private ServerConfig() {
        // Значения по умолчанию
        props.setProperty("server.port",    "9090");
        props.setProperty("server.threads", "10");
        props.setProperty("db.host",        "127.0.0.1");
        props.setProperty("db.port",        "3306");
        props.setProperty("db.name",        "stationery_store");
        props.setProperty("db.user",        "root");
        props.setProperty("db.password",    "Borovkova301172#");// заменить
        props.setProperty("db.pool.size",   "10");

        // Попытка загрузить файл конфигурации
        try (InputStream in = ServerConfig.class
                .getClassLoader()
                .getResourceAsStream("server.properties")) {
            if (in != null) {
                props.load(in);
                log.info("Конфигурация загружена из classpath: server.properties");
            } else {
                log.warn("server.properties не найден в classpath");
            }
        } catch (IOException e) {
            log.warn("Ошибка чтения server.properties из classpath: " + e.getMessage());
        }

        // 2. Дополнительно проверяем файл рядом с jar (переопределяет classpath)
        File cfg = new File("server.properties");
        if (cfg.exists()) {
            try (InputStream in = new FileInputStream(cfg)) {
                props.load(in);
                log.info("Конфигурация переопределена из файла: " + cfg.getAbsolutePath());
            } catch (IOException e) {
                log.warn("Не удалось прочитать server.properties с диска: " + e.getMessage());
            }
        }
    }

    /** Получить экземпляр Singleton (double-checked locking) */
    public static ServerConfig getInstance() {
        if (instance == null) {
            synchronized (ServerConfig.class) {
                if (instance == null) instance = new ServerConfig();
            }
        }
        return instance;
    }

    /** Применить аргументы командной строки: --key=value */
    public void applyArgs(String[] args) {
        for (String arg : args) {
            if (arg.startsWith("--")) {
                String[] parts = arg.substring(2).split("=", 2);
                if (parts.length == 2) {
                    props.setProperty(parts[0], parts[1]);
                    log.info("Параметр из CLI: " + parts[0] + "=" + parts[1]);
                }
            }
        }
    }

    public int    getServerPort()    { return Integer.parseInt(props.getProperty("server.port")); }
    public int    getThreadPoolSize(){ return Integer.parseInt(props.getProperty("server.threads")); }
    public String getDbHost()        { return props.getProperty("db.host"); }
    public int    getDbPort()        { return Integer.parseInt(props.getProperty("db.port")); }
    public String getDbName()        { return props.getProperty("db.name"); }
    public String getDbUser()        { return props.getProperty("db.user"); }
    public String getDbPassword()    { return props.getProperty("db.password"); }
    public int    getDbPoolSize()    { return Integer.parseInt(props.getProperty("db.pool.size")); }

    public String getJdbcUrl() {
        return String.format("jdbc:mysql://%s:%d/%s?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Minsk",
                getDbHost(), getDbPort(), getDbName());
    }
}
