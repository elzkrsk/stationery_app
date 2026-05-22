package com.stationery.client.network;

import com.stationery.protocol.Command;
import com.stationery.protocol.Request;
import com.stationery.protocol.Response;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;

public class ServerConnection {
    private String host;
    private int    port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream  in;
    private String  sessionToken;
    private boolean connected = false;

    public ServerConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public boolean connect() {
        try {
            socket = new Socket(host, port);
            socket.setKeepAlive(true);      // TCP keepalive
            socket.setSoTimeout(0);          // без таймаута
            socket.setTcpNoDelay(true);      // без задержки Nagle

            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in  = new ObjectInputStream(socket.getInputStream());
            connected = true;
            System.out.println("Подключено к серверу " + host + ":" + port);
            return true;
        } catch (IOException e) {
            System.err.println("Ошибка подключения: " + e.getMessage());
            connected = false;
            return false;
        }
    }

    public void disconnect() {
        connected = false;
        try {
            if (out    != null) out.close();
            if (in     != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException ignored) {}
    }

    public synchronized Response sendRequest(Request request) {
        // Если не подключены — попробовать переподключиться автоматически
        if (!connected || socket == null || socket.isClosed()) {
            System.out.println("Соединение потеряно — переподключение...");
            if (!reconnect()) {
                return Response.error("Нет соединения с сервером. Нажмите «Подключиться к серверу».");
            }
        }

        try {
            if (sessionToken != null) {
                request.setAuthToken(sessionToken);
            }

            out.writeObject(request);
            out.flush();
            out.reset(); // сбросить кэш ObjectOutputStream — важно!

            Response response = (Response) in.readObject();

            if (response.getSessionToken() != null) {
                sessionToken = response.getSessionToken();
            }

            return response;

        } catch (SocketException | EOFException e) {
            connected = false;
            System.err.println("Соединение разорвано: " + e.getMessage());
            // Попытка переподключиться и повторить запрос один раз
            if (reconnect()) {
                return sendRequest(request);
            }
            return Response.error("Соединение с сервером разорвано");
        } catch (IOException | ClassNotFoundException e) {
            connected = false;
            return Response.error("Ошибка передачи данных: " + e.getMessage());
        }
    }

    /** Переподключение с сохранением токена сессии */
    private boolean reconnect() {
        String savedToken = sessionToken;
        disconnect();
        boolean ok = connect();
        if (ok) sessionToken = savedToken; // восстановить токен
        return ok;
    }

    public Response sendCommand(Command command) {
        return sendRequest(new Request(command));
    }

    public Response sendCommand(Command command, Object payload) {
        return sendRequest(new Request(command, payload));
    }

    public boolean isConnected() {
        // Дополнительная проверка реального состояния сокета
        return connected && socket != null && !socket.isClosed() && socket.isConnected();
    }

    public String  getSessionToken()           { return sessionToken; }
    public void    setSessionToken(String t)   { this.sessionToken = t; }
    public void    clearSession()              { this.sessionToken = null; }
}