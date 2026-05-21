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

/**
 * Диспетчер бизнес-логики.
 * Принимает Request, возвращает Response.
 * Паттерн: Strategy — каждая команда реализует свою стратегию обработки.
 * Все методы — бизнес-логика только на сервере.
 */
public class StoreService {
    private static final Logger log = (Logger) LogManager.getLogger();

    private final DaoFactory    dao     = DaoFactory.getInstance();
    private final SessionManager sessions = SessionManager.getInstance();

    /** Главная точка входа — обработать запрос */
    public Response handle(Request req) {
        // Команды без авторизации
        if (req.getCommand() == Command.LOGIN)  return handleLogin(req);
        if (req.getCommand() == Command.PING)   return Response.ok("pong");

        // Проверка токена
        User currentUser = sessions.getUser(req.getAuthToken());
        if (currentUser == null) return Response.unauthorized("Необходима авторизация");
        if (!currentUser.isActive()) return Response.forbidden("Учётная запись заблокирована");

        try {
            return switch (req.getCommand()) {
                case LOGOUT             -> handleLogout(req);

                // Товары
                case GET_ALL_PRODUCTS   -> Response.ok(dao.getProductDao().findAll());
                case GET_PRODUCT_BY_ID  -> handleGetProductById(req);
                case SEARCH_PRODUCTS    -> handleSearchProducts(req);
                case ADD_PRODUCT        -> handleAddProduct(req, currentUser);
                case UPDATE_PRODUCT     -> handleUpdateProduct(req, currentUser);
                case DELETE_PRODUCT     -> handleDeleteProduct(req, currentUser);
                case UPDATE_STOCK       -> handleUpdateStock(req, currentUser);
                case GET_LOW_STOCK_PRODUCTS -> Response.ok(dao.getProductDao().findLowStock(10));

                // Категории
                case GET_ALL_CATEGORIES -> Response.ok(dao.getCategoryDao().findAll());
                case ADD_CATEGORY       -> handleAddCategory(req, currentUser);
                case UPDATE_CATEGORY    -> handleUpdateCategory(req, currentUser);
                case DELETE_CATEGORY    -> handleDeleteCategory(req, currentUser);

                // Поставщики
                case GET_ALL_SUPPLIERS  -> Response.ok(dao.getSupplierDao().findAll());
                case ADD_SUPPLIER       -> handleAddSupplier(req, currentUser);
                case UPDATE_SUPPLIER    -> handleUpdateSupplier(req, currentUser);
                case DELETE_SUPPLIER    -> handleDeleteSupplier(req, currentUser);

                // Клиенты
                case GET_ALL_CUSTOMERS  -> Response.ok(dao.getCustomerDao().findAll());
                case ADD_CUSTOMER       -> handleAddCustomer(req);
                case UPDATE_CUSTOMER    -> handleUpdateCustomer(req);
                case DELETE_CUSTOMER    -> handleDeleteCustomer(req, currentUser);

                // Заказы
                case GET_ALL_ORDERS     -> Response.ok(dao.getOrderDao().findAll());
                case GET_ORDER_BY_ID    -> handleGetOrderById(req);
                case CREATE_ORDER       -> handleCreateOrder(req);
                case GET_ORDER_ITEMS    -> handleGetOrderItems(req);

                // Пользователи
                case GET_ALL_USERS      -> handleGetAllUsers(currentUser);
                case ADD_USER           -> handleAddUser(req, currentUser);
                case UPDATE_USER        -> handleUpdateUser(req, currentUser);
                case DELETE_USER        -> handleDeleteUser(req, currentUser);
                case SET_USER_ACTIVE    -> handleSetUserActive(req, currentUser);

                // Отчёты
                case GET_SALES_REPORT   -> handleSalesReport(req, currentUser);
                case GET_STOCK_REPORT   -> Response.ok(dao.getProductDao().findAll());

                default -> Response.error("Неизвестная команда: " + req.getCommand());
            };
        } catch (SQLException e) {
            log.info("SQL ошибка: " + e.getMessage());
            return Response.error("Ошибка базы данных: " + e.getMessage());
        } catch (Exception e) {
            log.info("Ошибка: " + e.getMessage());
            return Response.error(e.getMessage());
        }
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
            return Response.error("Ошибка БД при авторизации");
        }
    }

    private Response handleLogout(Request req) {
        sessions.invalidate(req.getAuthToken());
        return Response.ok();
    }

    // ───────── Товары ─────────

    private Response handleGetProductById(Request req) throws SQLException {
        int id = (int) req.getPayload();
        return dao.getProductDao().findById(id)
                .map(Response::ok)
                .orElse(Response.error("Товар не найден"));
    }

    private Response handleSearchProducts(Request req) throws SQLException {
        String keyword = (String) req.getPayload();
        return Response.ok(dao.getProductDao().findByName(keyword));
    }

    private Response handleAddProduct(Request req, User user) throws SQLException {
        requireRole(user, User.Role.EMPLOYEE);
        Product p = (Product) req.getPayload();
        return Response.ok(dao.getProductDao().save(p));
    }

    private Response handleUpdateProduct(Request req, User user) throws SQLException {
        requireRole(user, User.Role.EMPLOYEE);
        Product p = (Product) req.getPayload();
        dao.getProductDao().update(p);
        return Response.ok();
    }

    private Response handleDeleteProduct(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getProductDao().delete((int) req.getPayload());
        return Response.ok();
    }

    private Response handleUpdateStock(Request req, User user) throws SQLException {
        requireRole(user, User.Role.EMPLOYEE);
        @SuppressWarnings("unchecked")
        Map<String, Integer> m = (Map<String, Integer>) req.getPayload();
        dao.getProductDao().updateStock(m.get("productId"), m.get("stock"));
        return Response.ok();
    }

    // ───────── Категории ─────────

    private Response handleAddCategory(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        return Response.ok(dao.getCategoryDao().save((Category) req.getPayload()));
    }

    private Response handleUpdateCategory(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getCategoryDao().update((Category) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteCategory(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getCategoryDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Поставщики ─────────

    private Response handleAddSupplier(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        return Response.ok(dao.getSupplierDao().save((Supplier) req.getPayload()));
    }

    private Response handleUpdateSupplier(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getSupplierDao().update((Supplier) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteSupplier(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getSupplierDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Клиенты ─────────

    private Response handleAddCustomer(Request req) throws SQLException {
        return Response.ok(dao.getCustomerDao().save((Customer) req.getPayload()));
    }

    private Response handleUpdateCustomer(Request req) throws SQLException {
        dao.getCustomerDao().update((Customer) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteCustomer(Request req, User user) throws SQLException {
        requireRole(user, User.Role.ADMIN);
        dao.getCustomerDao().delete((int) req.getPayload());
        return Response.ok();
    }

    // ───────── Заказы ─────────

    private Response handleGetOrderById(Request req) throws SQLException {
        int id = (int) req.getPayload();
        return dao.getOrderDao().findById(id)
                .map(Response::ok)
                .orElse(Response.error("Заказ не найден"));
    }

    private Response handleCreateOrder(Request req) throws SQLException {
        Order order = (Order) req.getPayload();
        order.recalculateTotal();
        return Response.ok(dao.getOrderDao().save(order));
    }

    private Response handleGetOrderItems(Request req) throws SQLException {
        return Response.ok(dao.getOrderDao().findItemsByOrderId((int) req.getPayload()));
    }

    // ───────── Пользователи ─────────

    private Response handleGetAllUsers(User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.ADMIN);
        List<User> users = dao.getUserDao().findAll();
        users.replaceAll(User::withoutPassword);
        return Response.ok(users);
    }

    private Response handleAddUser(Request req, User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.ADMIN);
        User newUser = (User) req.getPayload();
        newUser.setPasswordHash(PasswordUtil.hash(newUser.getPasswordHash())); // payload содержит plain pwd
        return Response.ok(dao.getUserDao().save(newUser).withoutPassword());
    }

    private Response handleUpdateUser(Request req, User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.ADMIN);
        dao.getUserDao().update((User) req.getPayload());
        return Response.ok();
    }

    private Response handleDeleteUser(Request req, User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.ADMIN);
        dao.getUserDao().delete((int) req.getPayload());
        return Response.ok();
    }

    private Response handleSetUserActive(Request req, User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.ADMIN);
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) req.getPayload();
        dao.getUserDao().setActive((int) m.get("userId"), (boolean) m.get("active"));
        return Response.ok();
    }

    // ───────── Отчёты ─────────

    @SuppressWarnings("unchecked")
    private Response handleSalesReport(Request req, User currentUser) throws SQLException {
        requireRole(currentUser, User.Role.EMPLOYEE);
        Map<String, String> params = (Map<String, String>) req.getPayload();
        LocalDate from = LocalDate.parse(params.get("from"));
        LocalDate to   = LocalDate.parse(params.get("to"));
        return Response.ok(dao.getOrderDao().getSalesReport(from, to));
    }

    // ───────── Вспомогательные ─────────

    /** Проверка роли — бросает исключение при недостаточных правах */
    private void requireRole(User user, User.Role required) {
        if (!user.hasRole(required))
            throw new SecurityException("Недостаточно прав. Требуется: " + required);
    }
}
