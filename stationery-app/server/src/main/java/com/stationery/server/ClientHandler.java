package com.stationery.server;

import com.stationery.protocol.Request;
import com.stationery.protocol.Response;
import com.stationery.service.StoreService;

import java.io.*;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**
 * Обработчик одного клиентского подключения.
 * Выполняется в отдельном потоке (ThreadPoolExecutor).
 * Читает Request → делегирует StoreService → отправляет Response.
 */
public class ClientHandler implements Runnable {
    private static final Logger log = (Logger) LogManager.getLogger();

    private final Socket       socket;
    private final StoreService service;

    public ClientHandler(Socket socket, StoreService service) {
        this.socket  = socket;
        this.service = service;
    }

    @Override
    public void run() {
        String clientAddr = socket.getRemoteSocketAddress().toString();
        log.info("Подключён клиент: " + clientAddr);

        try (ObjectInputStream  in  = new ObjectInputStream(socket.getInputStream());
             ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream())) {

            out.flush(); // сначала flush для ObjectOutputStream (важно для синхронизации)

            // Цикл обработки запросов в рамках одного соединения
            while (!socket.isClosed()) {
                try {
                    Request  req  = (Request) in.readObject();
                    log.info("← " + clientAddr + " | " + req.getCommand());
                    Response resp = service.handle(req);
                    out.writeObject(resp);
                    out.flush();
                    out.reset(); // сбросить кэш ObjectOutputStream
                    log.info("→ " + clientAddr + " | " + resp.getStatus());
                } catch (EOFException | java.net.SocketException e) {
                    // Клиент закрыл соединение — нормальная ситуация
                    break;
                } catch (ClassNotFoundException e) {
                    log.warn("Неизвестный класс в запросе: " + e.getMessage());
                    out.writeObject(Response.error("Неизвестный тип запроса"));
                    out.flush();
                }
            }
        } catch (IOException e) {
            log.warn("Ошибка I/O с клиентом " + clientAddr + ": " + e.getMessage());
        } finally {
            try { socket.close(); } catch (IOException ignored) {}
            log.info("Отключён клиент: " + clientAddr);
        }
    }
}
