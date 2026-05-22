package com.stationery.client.ui;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import com.stationery.client.network.ServerConnection;
import com.stationery.client.ui.views.*;
import com.stationery.model.User;

public class MainWindow {
    private Stage stage;
    private ServerConnection serverConnection;

    private BorderPane root;
    private LoginView loginView;
    private RegisterView registerView;
    private GuestDashboardView guestDashboardView;

    // Основные представления
    private ProductsView productsView;
    private CategoriesView categoriesView;
    private SuppliersView suppliersView;
    private CustomersView customersView;
    private OrdersView ordersView;
    private ReportsView reportsView;
    private UsersView usersView;

    private User currentUser;   // ← важно для проверки роли

    public MainWindow(Stage stage, ServerConnection serverConnection) {
        this.stage = stage;
        this.serverConnection = serverConnection;
        initializeUI();
    }

    private void initializeUI() {
        root = new BorderPane();
        root.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 11px;");

        guestDashboardView = new GuestDashboardView(serverConnection, this);
        root.setCenter(guestDashboardView.getView());

        Scene scene = new Scene(root, 1200, 800);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());

        stage.setTitle("Магазин канцтоваров — Гостевой режим");
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> onClose());
    }

    public void show() {
        stage.show();
    }

    public void showLoginScreen() {
        if (loginView == null) loginView = new LoginView(this, serverConnection);
        root.setCenter(loginView.getView());
        stage.setTitle("Вход в систему");
    }

    public void showRegisterScreen() {
        if (registerView == null) registerView = new RegisterView(this, serverConnection);
        root.setCenter(registerView.getView());
        stage.setTitle("Регистрация");
    }

    public void onLoginSuccess(User user) {
        this.currentUser = user;

        // Товары и категории — доступны всем
        this.productsView   = new ProductsView(serverConnection, user);
        this.categoriesView = new CategoriesView(serverConnection, user);

        // Остальные вьюхи — только для EMPLOYEE и ADMIN
        if (user.getRole() != User.Role.GUEST) {
            this.suppliersView = new SuppliersView(serverConnection, user);
            this.customersView = new CustomersView(serverConnection, user);
            this.ordersView    = new OrdersView(serverConnection, user);
            this.reportsView   = new ReportsView(serverConnection, user);
        }

        // Пользователи — только ADMIN
        if (user.getRole() == User.Role.ADMIN) {
            this.usersView = new UsersView(serverConnection, user);
        }

        root.setTop(createMenuBar(user));
        root.setCenter(productsView.getView());
        stage.setTitle("Магазин канцтоваров — " + user.getFullName() + " (" + user.getRole() + ")");
    }

    private HBox createMenuBar(User user) {
        HBox menuBar = new HBox();
        menuBar.setStyle("-fx-background-color: #34495e; -fx-padding: 10px;");
        menuBar.setSpacing(10);

        HBox navButtons = new HBox(10);

        boolean isAdmin    = user.getRole() == User.Role.ADMIN;
        boolean isEmployee = user.getRole() == User.Role.EMPLOYEE;
        boolean isGuest    = user.getRole() == User.Role.GUEST;

        // Товары — все роли видят
        navButtons.getChildren().add(createNavButton("Товары", productsView));

        // Категории — все роли видят (только просмотр)
        navButtons.getChildren().add(createNavButton("Категории", categoriesView));

        // Поставщики — только EMPLOYEE и ADMIN
        if (isAdmin || isEmployee) {
            navButtons.getChildren().add(createNavButton("Поставщики", suppliersView));
        }

        // Клиенты — только EMPLOYEE и ADMIN
        if (isAdmin || isEmployee) {
            navButtons.getChildren().add(createNavButton("Клиенты", customersView));
        }

        // Заказы — только EMPLOYEE и ADMIN
        if (isAdmin || isEmployee) {
            navButtons.getChildren().add(createNavButton("Заказы", ordersView));
        }

        // Отчёты — только ADMIN
        if (isAdmin) {
            navButtons.getChildren().add(createNavButton("Отчёты", reportsView));
        }

        // Пользователи — только ADMIN
        if (isAdmin) {
            navButtons.getChildren().add(createNavButton("Пользователи", usersView));
        }

        // Правая часть — имя пользователя и кнопка выхода
        HBox userSection = new HBox(10);
        userSection.setAlignment(Pos.CENTER_RIGHT);
        HBox.setHgrow(userSection, javafx.scene.layout.Priority.ALWAYS);

        Label userLabel = new Label(user.getFullName() + " (" + user.getRole() + ")");
        userLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

        Button btnLogout = new Button("Выход");
        btnLogout.setStyle("-fx-padding: 8px 15px;");
        btnLogout.setOnAction(e -> onLogout());

        userSection.getChildren().addAll(userLabel, btnLogout);
        menuBar.getChildren().addAll(navButtons, userSection);
        return menuBar;
    }
    public void showGuestDashboard() {
        root.setTop(null);
        root.setCenter(guestDashboardView.getView());
        stage.setTitle("Магазин канцтоваров — Гостевой режим");
        currentUser  = null;
        loginView    = null;
        registerView = null;
    }

    private Button createNavButton(String text, BaseView view) {
        Button btn = new Button(text);
        btn.setStyle("-fx-padding: 8px 15px; -fx-text-fill: white; " +
                "-fx-background-color: #2c3e50; -fx-cursor: hand;");
        btn.setOnAction(e -> root.setCenter(view.getView()));
        return btn;
    }

    private void onLogout() {
        // Не отключаемся от сервера — только сбрасываем сессию
        if (serverConnection.isConnected()) {
            try {
                serverConnection.sendCommand(com.stationery.protocol.Command.LOGOUT);
            } catch (Exception ignored) {}
            serverConnection.clearSession(); // сбросить токен
        }
        root.setTop(null);
        root.setCenter(guestDashboardView.getView());
        stage.setTitle("Магазин канцтоваров — Гостевой режим");
        currentUser = null;
        // Сбросить кэшированные вьюхи входа чтобы пересоздались со свежим состоянием
        loginView    = null;
        registerView = null;
    }

    private void onClose() {
        if (serverConnection.isConnected()) serverConnection.disconnect();
    }
}