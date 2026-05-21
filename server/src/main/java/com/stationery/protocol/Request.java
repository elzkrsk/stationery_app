package com.stationery.protocol;

import java.io.Serializable;

/**
 * Универсальный запрос от клиента к серверу.
 * Сериализуется и передаётся через ObjectOutputStream.
 */
public class Request implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Command command;
    private final Object  payload;   // параметры команды (модель, строка, Map и т.д.)
    private String        authToken; // токен сессии после логина

    public Request(Command command, Object payload) {
        this.command = command;
        this.payload = payload;
    }

    public Request(Command command) {
        this(command, null);
    }

    // Геттеры / сеттеры
    public Command getCommand()              { return command; }
    public Object  getPayload()              { return payload; }
    public String  getAuthToken()            { return authToken; }
    public void    setAuthToken(String t)    { this.authToken = t; }

    @Override
    public String toString() {
        return "Request{cmd=" + command + ", payload=" + payload + "}";
    }
}
