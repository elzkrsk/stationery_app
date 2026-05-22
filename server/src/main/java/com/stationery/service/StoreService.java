package com.stationery.service;

import com.stationery.dao.*;
import com.stationery.model.*;
import com.stationery.protocol.Command;
import com.stationery.protocol.Request;
import com.stationery.protocol.Response;
import com.stationery.util.PasswordUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;

public class StoreService {
    private static final Logger log = (Logger) LogManager.getLogger();

    private final DaoFactory     dao      = DaoFactory.getInstance();
    private final SessionManager sessions = SessionManager.getInstance();

    public Response handle(Request req) {
        if (req.getCommand() == Command.LOGIN)    return handleLogin(req);
        if (req.getCommand() == Command.REGISTER) return handleRegister(req); // ← добавь
        if (req.getCommand() == Command.PING)     return Response.ok("pong");
        // Команды без авторизации — доступны всем включая гостя
        if (req.getCommand() == Command.LOGIN)  return handleLogin(req);
        if (req.getCommand() == Command.PING)   return Response.ok("pong");

        // Команды доступные без логина (гость)
        if (req.getCommand() == Command.GET_ALL_PRODUCTS
                || req.getCommand() == Command.GET_PRODUCT_BY_ID
                || req.getCommand() == Command.SEARCH_PRODUCTS
                || req.getCommand() == Command.GET_ALL_CATEGORIES) {
            try {
                return handleGuestCommand(req);
            } catch (SQLException e) {
                return Response.error("Ошибка базы данных: " + e.getMessage());
            }
        }

        // Все остальные команды — требуют авторизации
        User currentUser = sessions.getUser(req.getAuthToken());
        if (currentUser == null) return Response.unauthorized("Необходима авторизация");
        if (!currentUser.isActive()) return Response.forbidden("Учётная запись заблокирована");

        try {
            return switch (req.getCommand()) {
                case LOGOUT -> handleLogout(req);

                // Товары — просмотр: EMPLOYEE + ADMIN
                case UPDATE_STOCK           -> handleUpdateStock(req, currentUser);
                case GET_LOW_STOCK_PRODUCTS -> handleGetLowStock(currentUser);

                // Товары — изменение: только ADMIN
                case ADD_PRODUCT            -> handleAddProduct(req, currentUser);
                case UPDATE_PRODUCT         -> handleUpdateProduct(req, currentUser);
                case DELETE_PRODUCT         -> handleDeleteProduct(req, currentUser);

                // Категории — просмотр: EMPLOYEE + ADMIN, изменение: только ADMIN
                case GET_ALL_SUPPLIERS      -> handleGetAllSuppliers(currentUser);
                case ADD_CATEGORY           -> handleAddCategory(req, currentUser);
                case UPDATE_CATEGORY        -> handleUpdateCategory(req, currentUser);
                case DELETE_CATEGORY        -> handleDeleteCategory(req, currentUser);

                // Поставщики — просмотр: EMPLOYEE + ADMIN, изменение: только ADMIN
                case ADD_SUPPLIER           -> handleAddSupplier(req, currentUser);
                case UPDATE_SUPPLIER        -> handleUpdateSupplier(req, currentUser);
                case DELETE_SUPPLIER        -> handleDeleteSupplier(req, currentUser);

                // Клиенты — EMPLOYEE + ADMIN (удаление только ADMIN)
                case GET_ALL_CUSTOMERS      -> handleGetAllCustomers(currentUser);
                case ADD_CUSTOMER           -> handleAddCustomer(req, currentUser);
                case UPDATE_CUSTOMER        -> handleUpdateCustomer(req, currentUser);
                case DELETE_CUSTOMER        -> handleDeleteCustomer(req, currentUser);

                // Заказы — EMPLOYEE + ADMIN
                case GET_ALL_ORDERS         -> handleGetAllOrders(currentUser);
                case GET_ORDER_BY_ID        -> handleGetOrderById(req, currentUser);
                case CREATE_ORDER           -> handleCreateOrder(req, currentUser);
                case GET_ORDER_ITEMS        -> handleGetOrderItems(req, currentUser);

                // Пользователи — только ADMIN
                case GET_ALL_USERS          -> handleGetAllUsers(currentUser);
                case ADD_USER               -> handleAddUser(req, currentUser);
                case UPDATE_USER            -> handleUpdateUser(req, currentUser);
                case DELETE_USER            -> handleDeleteUser(req, currentUser);
                case SET_USER_ACTIVE        -> handleSetUserActive(req, currentUser);

                // Отчёты — только ADMIN
                case GET_SALES_REPORT       -> handleSalesReport(req, currentUser);
                case GET_STOCK_REPORT       -> handleStockReport(currentUser);

                default -> Response.error("Неизвестная команда: " + req.getCommand());
            };
        } catch (SecurityException e) {
            log.warn("Отказ в доступе: " + e.getMessage());
            return Response.forbidden(e.getMessage());
        } catch (SQLException e) {
            log.error("SQL ошибка: " + e.getMessage());
            return Response.error("Ошибка базы данных: " + e.getMessage());
        } catch (Exception e) {
            log.error("Ошибка: " + e.getMessage());
            return Response.error(e.getMessage());
        }
    }

    // ───────── Гостевые команды (без токена) ─────────

    private Response handleGuestCommand(Request req) throws SQLException {
        return switch (req.getCommand()) {
            case GET_ALL_PRODUCTS   -> Response.ok(dao.getProductDao().findAll());
            case GET_PRODUCT_BY_ID  -> {
                int id = (int) req.getPayload();
                yield dao.getProductDao().findById(id)
                        .map(Response::ok)
                        .orElse(Response.error("Товар не найден"));
            }
            case SEARCH_PRODUCTS    -> Response.ok(dao.getProductDao().findByName((String) req.getPayload()));
            case GET_ALL_CATEGORIES -> Response.ok(dao.getCategoryDao().findAll());
            default                 -> Response.error("Недоступно");
        };
    }

    // ───────── Авторизация ─────────

    private Response handleLogin(Request req) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, String> creds = (Map<String, String>) req.getPayload();
            String username = creds.get("username");
            String password = creds.get("password");

            Optional<User> opt = dao.getUserDao().findByUsername(username);
            if (opt.isEmpty()) return Response.unauthorized("Пользователь не найден");

            User user = opt.get();
            if (!user.isActive()) return Response.forbidden("Учётная запись заблокирована");
            if (!PasswordUtil.verify(password, user.getPasswordHash()))
                return Response.unauthorized("Неверный пароль");

            String token = sessions.createSession(user);
            Response resp = Response.ok(user.withoutPassword());
            resp.setSessionToken(token);
            log.info("Вход: " + username + " [" + user.getRole() + "]");
            return resp;
        } catch (SQLException e) {
            e.printStackTrace();
            log.warn("Ошибка БД при авторизации");
            return Response.error("Ошибка БД при авторизации");
        }
    }

    private Response handleLogout(Request req) {
        sessions.invalidate(req.getAuthToken());
        return Response.ok();
    }
    private Response handleRegister(Request req) {
        try {
            User newUser = (User) req.getPayload();
            if (newUser.getUsername() == null || newUser.getUsername().isBlank())
                return Response.error("Логин не может быть пустым");
            if (newUser.getPasswordHash() == null || newUser.getPasswordHash().length() < 3)
                return Response.error("Пароль слишком короткий");
            if (newUser.getFullName() == null || newUser.getFullName().isBlank())
                return Response.error("ФИО не может быть пустым");

            // Проверить что логин не занят
            if (dao.getUserDao().findByUsername(newUser.getUsername()).isPresent())
                return Response.error("Пользователь с таким логином уже существует");

            // Публичная регистрация — всегда EMPLOYEE
            newUser.setRole(User.Role.EMPLOYEE);
            newUser.setActive(true);
            newUser.setPasswordHash(PasswordUtil.hash(newUser.getPasswordHash()));

            User saved = dao.getUserDao().save(newUser);
            log.info("Новый пользователь зарегистрирован: " + newUser.getUsername());
            return Response.ok(saved.withoutPassword());
        } catch (SQLException e) {
            log.error("Ошибка БД при регистрации: " + e.getMessage());
            return Response.error("Ошибка базы данных");
        }
    }
    // ───────── Товары ─────────

    private Response handleAddProduct(Request req, User user) throws SQLException {
        requireAdmin(user);
        return Response.ok(dao.getProductDao().save((Product) req.getPayload()));
    }

    private Response handleUpdateProduct(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getProductDao().update((Product) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteProduct(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getProductDao().delete((int) req.getPayload());
        return Response.ok();
    }

    private Response handleUpdateStock(Request req, User user) throws SQLException {
        requireEmployee(user);
        @SuppressWarnings("unchecked")
        Map<String, Integer> m = (Map<String, Integer>) req.getPayload();
        dao.getProductDao().updateStock(m.get("productId"), m.get("stock"));
        return Response.ok();
    }

    private Response handleGetLowStock(User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getProductDao().findLowStock(10));
    }

    // ───────── Категории ─────────

    private Response handleAddCategory(Request req, User user) throws SQLException {
        requireAdmin(user);
        return Response.ok(dao.getCategoryDao().save((Category) req.getPayload()));
    }

    private Response handleUpdateCategory(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getCategoryDao().update((Category) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteCategory(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getCategoryDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Поставщики ─────────

    private Response handleGetAllSuppliers(User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getSupplierDao().findAll());
    }

    private Response handleAddSupplier(Request req, User user) throws SQLException {
        requireAdmin(user);
        return Response.ok(dao.getSupplierDao().save((Supplier) req.getPayload()));
    }

    private Response handleUpdateSupplier(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getSupplierDao().update((Supplier) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteSupplier(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getSupplierDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Клиенты ─────────

    private Response handleGetAllCustomers(User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getCustomerDao().findAll());
    }

    private Response handleAddCustomer(Request req, User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getCustomerDao().save((Customer) req.getPayload()));
    }

    private Response handleUpdateCustomer(Request req, User user) throws SQLException {
        requireEmployee(user);
        dao.getCustomerDao().update((Customer) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteCustomer(Request req, User user) throws SQLException {
        requireAdmin(user);
        dao.getCustomerDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Заказы ─────────

    private Response handleGetAllOrders(User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getOrderDao().findAll());
    }

    private Response handleGetOrderById(Request req, User user) throws SQLException {
        requireEmployee(user);
        int id = (int) req.getPayload();
        return dao.getOrderDao().findById(id)
                .map(Response::ok)
                .orElse(Response.error("Заказ не найден"));
    }

    private Response handleCreateOrder(Request req, User user) throws SQLException {
        requireEmployee(user);
        Order order = (Order) req.getPayload();
        order.recalculateTotal();
        return Response.ok(dao.getOrderDao().save(order));
    }

    private Response handleGetOrderItems(Request req, User user) throws SQLException {
        requireEmployee(user);
        return Response.ok(dao.getOrderDao().findItemsByOrderId((int) req.getPayload()));
    }

    // ───────── Пользователи ─────────

    private Response handleGetAllUsers(User user) throws SQLException {
        requireAdmin(user);
        List<User> users = dao.getUserDao().findAll();
        users.replaceAll(User::withoutPassword);
        return Response.ok(users);
    }

    private Response handleAddUser(Request req, User currentUser) throws SQLException {
        requireAdmin(currentUser);
        User newUser = (User) req.getPayload();
        newUser.setPasswordHash(PasswordUtil.hash(newUser.getPasswordHash()));
        return Response.ok(dao.getUserDao().save(newUser).withoutPassword());
    }

    private Response handleUpdateUser(Request req, User currentUser) throws SQLException {
        requireAdmin(currentUser);
        dao.getUserDao().update((User) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteUser(Request req, User currentUser) throws SQLException {
        requireAdmin(currentUser);
        dao.getUserDao().delete((int) req.getPayload());
        return Response.ok();
    }

    private Response handleSetUserActive(Request req, User currentUser) throws SQLException {
        requireAdmin(currentUser);
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) req.getPayload();
        dao.getUserDao().setActive((int) m.get("userId"), (boolean) m.get("active"));
        return Response.ok();
    }

    // ───────── Отчёты ─────────

    @SuppressWarnings("unchecked")
    private Response handleSalesReport(Request req, User user) throws SQLException {
        requireAdmin(user);
        Map<String, String> params = (Map<String, String>) req.getPayload();
        LocalDate from = LocalDate.parse(params.get("from"));
        LocalDate to   = LocalDate.parse(params.get("to"));
        return Response.ok(dao.getOrderDao().getSalesReport(from, to));
    }

    private Response handleStockReport(User user) throws SQLException {
        requireAdmin(user);
        return Response.ok(dao.getProductDao().findAll());
    }

    // ───────── Проверки ролей ─────────

    /** Только ADMIN */
    private void requireAdmin(User user) {
        if (user.getRole() != User.Role.ADMIN)
            throw new SecurityException("Недостаточно прав. Требуется роль: ADMIN");
    }

    /** EMPLOYEE или ADMIN */
    private void requireEmployee(User user) {
        if (user.getRole() == User.Role.GUEST)
            throw new SecurityException("Недостаточно прав. Требуется роль: EMPLOYEE или ADMIN");
    }
}