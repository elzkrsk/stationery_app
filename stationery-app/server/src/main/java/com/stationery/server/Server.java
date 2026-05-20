package com.stationery.server;

import com.stationery.service.StoreService;
import com.stationery.util.ConnectionPool;
import com.stationery.util.ServerConfig;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**
 * Многопоточный TCP-сервер магазина канцелярских товаров.
 *
 * Запуск:
 *   java -jar server.jar
 *   java -jar server.jar --server.port=9090 --db.password=secret
 *
 * Настройки берутся из server.properties или аргументов командной строки.
 */
public class Server { //ты укатила отменя на своем бентли а я осталя жевать одиноко дирол под дождем, СКУШАЛ ТВИКС В ОДНОГО !!!! А МОГЛИ БЫ ВДВОЕМ
    private static final Logger log = (Logger) LogManager.getLogger();

    private final int             port;
    private final ExecutorService threadPool;
    private final StoreService    service;
    private volatile boolean      running = false;
    private ServerSocket          serverSocket;

    public Server(int port, int poolSize) {
        this.port       = port;
        this.threadPool = Executors.newFixedThreadPool(poolSize);
        this.service    = new StoreService();
    }

    /** Запустить сервер */
    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running      = true;
        log.info("══════════════════════════════════════════");
        log.info("  Сервер запущен на порту: " + port);
        log.info("  Потоков в пуле: " + ServerConfig.getInstance().getThreadPoolSize());
        log.info("══════════════════════════════════════════");

        // Хук для корректного завершения при Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                clientSocket.setSoTimeout(60_000); // 60 сек таймаут на чтение
                threadPool.submit(new ClientHandler(clientSocket, service));
            } catch (IOException e) {
                if (running) log.warn("Ошибка приёма соединения: " + e.getMessage());
            }
        }
    }

    /** Остановить сервер */
    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
        } catch (IOException ignored) {}

        threadPool.shutdown();
        try {
            if (!threadPool.awaitTermination(10, TimeUnit.SECONDS))
                threadPool.shutdownNow();
        } catch (InterruptedException e) {
            threadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }

        try { ConnectionPool.getInstance().shutdown(); } catch (Exception ignored) {}
        log.info("Сервер остановлен.");
    }

    // ─── Точка входа ───

    public static void main(String[] args) {

        ServerConfig cfg = ServerConfig.getInstance();
        cfg.applyArgs(args);

        log.info("БД: " + cfg.getJdbcUrl());

        Server server = new Server(cfg.getServerPort(), cfg.getThreadPoolSize());
        try {
            server.start();
        } catch (IOException e) {
            log.info("Не удалось запустить сервер: " + e.getMessage());
            System.exit(1);
        }
    }


}
