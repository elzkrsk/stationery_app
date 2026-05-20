package com.stationery.protocol;

import java.io.Serializable;

/**
 * Универсальный ответ сервера клиенту.
 */
public class Response implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Status { OK, ERROR, UNAUTHORIZED, FORBIDDEN }

    private final Status status;
    private final Object data;          // полезная нагрузка (список, объект, null)
    private final String message;       // сообщение об ошибке или описание
    private String       sessionToken;  // выдаётся при успешном LOGIN

    // Конструктор успешного ответа с данными
    public Response(Object data) {
        this.status  = Status.OK;
        this.data    = data;
        this.message = null;
    }

    // Конструктор ответа с произвольным статусом
    public Response(Status status, String message) {
        this.status  = status;
        this.data    = null;
        this.message = message;
    }

    // Фабричные методы для удобства
    public static Response ok(Object data)           { return new Response(data); }
    public static Response ok()                      { return new Response(null); }
    public static Response error(String msg)         { return new Response(Status.ERROR,        msg); }
    public static Response unauthorized(String msg)  { return new Response(Status.UNAUTHORIZED,  msg); }
    public static Response forbidden(String msg)     { return new Response(Status.FORBIDDEN,     msg); }

    public Status getStatus()                        { return status; }
    public Object getData()                          { return data; }
    public String getMessage()                       { return message; }
    public String getSessionToken()                  { return sessionToken; }
    public void   setSessionToken(String t)          { this.sessionToken = t; }
    public boolean isOk()                            { return status == Status.OK; }

    @Override
    public String toString() {
        return "Response{status=" + status + ", msg=" + message + "}";
    }
}
