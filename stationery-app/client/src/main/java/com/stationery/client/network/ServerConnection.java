package com.stationery.client.network;

import com.stationery.protocol.Command;
import com.stationery.protocol.Request;
import com.stationery.protocol.Response;

import java.io.*;
import java.net.Socket;
import java.net.SocketException;

/**
 * Управляет соединением с сервером.
 * Отправляет Request и получает Response через сериализацию объектов.
 */
public class ServerConnection {
    private String host;
    private int port;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String sessionToken;
    private boolean connected = false;

    public ServerConnection(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /**
     * Подключиться к серверу
     */
    public boolean connect() {
        try {
            socket = new Socket(host, port);
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());
            connected = true;
            System.out.println("Подключено к серверу " + host + ":" + port);
            return true;
        } catch (IOException e) {
            System.err.println("Ошибка подключения: " + e.getMessage());
            connected = false;
            return false;
        }
    }

    /**
     * Отключиться от сервера
     */
    public void disconnect() {
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
            connected = false;
            System.out.println("Отключено от сервера");
        } catch (IOException e) {
            System.err.println("Ошибка отключения: " + e.getMessage());
        }
    }

    /**
     * Отправить запрос и получить ответ
     */
    public Response sendRequest(Request request) {
        if (!connected) {
            return Response.error("Не подключено к серверу");
        }

        try {
            // Добавить токен сессии если есть
            if (sessionToken != null) {
                request.setAuthToken(sessionToken);
            }

            // Отправить запрос
            out.writeObject(request);
            out.flush();

            // Получить ответ
            Response response = (Response) in.readObject();

            // Сохранить токен сессии если он был выдан
            if (response.getSessionToken() != null) {
                sessionToken = response.getSessionToken();
            }

            return response;
        } catch (SocketException e) {
            connected = false;
            return Response.error("Соединение разорвано: " + e.getMessage());
        } catch (EOFException e) {
            connected = false;
            return Response.error("Сервер закрыл соединение");
        } catch (IOException | ClassNotFoundException e) {
            return Response.error("Ошибка передачи данных: " + e.getMessage());
        }
    }

    /**
     * Простой запрос к серверу (без параметров)
     */
    public Response sendCommand(Command command) {
        return sendRequest(new Request(command));
    }

    /**
     * Запрос с параметром
     */
    public Response sendCommand(Command command, Object payload) {
        return sendRequest(new Request(command, payload));
    }

    public boolean isConnected() {
        return connected;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String token) {
        this.sessionToken = token;
    }
}
