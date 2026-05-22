package com.stationery.protocol;

/**
 * Перечисление всех команд протокола клиент-сервер.
 * Паттерн: Command (команда как объект).
 */
public enum Command {
    // Авторизация, Регистрация
    LOGIN,
    LOGOUT,
    REGISTER,

    // Товары
    GET_ALL_PRODUCTS,
    GET_PRODUCT_BY_ID,
    SEARCH_PRODUCTS,
    ADD_PRODUCT,
    UPDATE_PRODUCT,
    DELETE_PRODUCT,

    // Категории
    GET_ALL_CATEGORIES,
    ADD_CATEGORY,
    UPDATE_CATEGORY,
    DELETE_CATEGORY,

    // Поставщики
    GET_ALL_SUPPLIERS,
    ADD_SUPPLIER,
    UPDATE_SUPPLIER,
    DELETE_SUPPLIER,

    // Клиенты
    GET_ALL_CUSTOMERS,
    ADD_CUSTOMER,
    UPDATE_CUSTOMER,
    DELETE_CUSTOMER,

    // Заказы
    GET_ALL_ORDERS,
    GET_ORDER_BY_ID,
    CREATE_ORDER,
    GET_ORDER_ITEMS,

    // Пользователи (только для ADMIN)
    GET_ALL_USERS,
    ADD_USER,
    UPDATE_USER,
    DELETE_USER,
    SET_USER_ACTIVE,

    // Отчёты
    GET_SALES_REPORT,
    GET_STOCK_REPORT,
    GET_LOW_STOCK_PRODUCTS,

    // Управление запасами
    UPDATE_STOCK,

    // Служебные
    PING,
    ERROR
}