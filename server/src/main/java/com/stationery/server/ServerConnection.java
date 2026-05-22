package com.stationery.server;

import com.stationery.protocol.Command;
import com.stationery.protocol.Request;
import com.stationery.protocol.Response;

import java.io.*;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

/**
 * Сетевое соединение клиента с сервером.
 * Используется из JavaFX-приложения.
 * Thread-safe: методы synchronized.
 */
public class ServerConnection implements Closeable {
    private static final Logger log = (Logger) LogManager.getLogger();

    private Socket             socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;
    private String             sessionToken;
    private boolean            connected = false;

    public ServerConnection() {}

    /** Установить соединение */
    public synchronized void connect(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(10*60*1000);
        // ObjectOutputStream сначала!
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in  = new ObjectInputStream(socket.getInputStream());
        connected = true;
        log.info("Подключено к серверу " + host + ":" + port);
    }

    /** Отправить запрос и получить ответ */
    public synchronized Response send(Request req) throws IOException {
        if (!connected) throw new IOException("Нет соединения с сервером");
        try {
            req.setAuthToken(sessionToken);
            out.writeObject(req);
            out.flush();
            out.reset();
            return (Response) in.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Неизвестный тип ответа: " + e.getMessage(), e);
        }
    }

    /** Удобный метод: создать и отправить запрос */
    public Response send(Command cmd, Object payload) throws IOException {
        return send(new Request(cmd, payload));
    }

    public Response send(Command cmd) throws IOException {
        return send(new Request(cmd));
    }

    /** Установить токен сессии после логина */
    public void setSessionToken(String token) { this.sessionToken = token; }
    public String getSessionToken()            { return sessionToken; }
    public boolean isConnected()               { return connected && socket != null && !socket.isClosed(); }

    @Override
    public synchronized void close() {
        connected = false;
        try {
            if (out != null) out.close();
            if (in  != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
        log.info("Соединение закрыто");
    }
}
