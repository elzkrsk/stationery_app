package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import com.stationery.client.network.ServerConnection;
import com.stationery.client.ui.MainWindow;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import com.stationery.model.User;
import java.util.HashMap;
import java.util.Map;

public class LoginView {
    private MainWindow mainWindow;
    private ServerConnection serverConnection;
    private VBox root;

    public LoginView(MainWindow mainWindow, ServerConnection serverConnection) {
        this.mainWindow = mainWindow;
        this.serverConnection = serverConnection;
        initializeUI();
    }

    private void initializeUI() {
        root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(50));
        root.setStyle("-fx-background-color: #ecf0f1;");

        Label title = new Label("Магазин канцтоваров");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        VBox form = createLoginForm();

        // Кнопка возврата в главное меню
        Button btnBack = new Button("← Главное меню");
        btnBack.setStyle("-fx-font-size: 13px; -fx-padding: 8 20; " +
                "-fx-background-color: transparent; -fx-text-fill: #64748b; " +
                "-fx-cursor: hand; -fx-underline: true;");
        btnBack.setOnAction(e -> mainWindow.showGuestDashboard());

        root.getChildren().addAll(title, form, btnBack);
    }

    private VBox createLoginForm() {
        VBox form = new VBox(15);
        form.setPadding(new Insets(30));
        form.setStyle("-fx-border-color: #bdc3c7; -fx-border-radius: 5; " +
                "-fx-background-color: white;");
        form.setMaxWidth(400);

        Label lblUsername = new Label("Логин:");
        lblUsername.setStyle("-fx-font-weight: bold;");
        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Введите логин");
        txtUsername.setPrefHeight(35);

        Label lblPassword = new Label("Пароль:");
        lblPassword.setStyle("-fx-font-weight: bold;");
        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Введите пароль");
        txtPassword.setPrefHeight(35);

        // Статус соединения
        Label lblStatus = new Label("Не подключено");
        lblStatus.setStyle("-fx-text-fill: #e74c3c;");

        Button btnConnect = new Button("Подключиться к серверу");
        btnConnect.setPrefWidth(Double.MAX_VALUE);
        btnConnect.setPrefHeight(35);
        btnConnect.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; -fx-cursor: hand;");
        btnConnect.setOnAction(e -> {
            if (serverConnection.isConnected()) {
                lblStatus.setText("✅ Подключено");
                lblStatus.setStyle("-fx-text-fill: #27ae60;");
                showInfo("Уже подключено к серверу");
            } else if (serverConnection.connect()) {
                lblStatus.setText("✅ Подключено");
                lblStatus.setStyle("-fx-text-fill: #27ae60;");
                showInfo("Успешно подключено к серверу");
            } else {
                lblStatus.setText("❌ Не подключено");
                lblStatus.setStyle("-fx-text-fill: #e74c3c;");
                showError("Не удалось подключиться к серверу на localhost:9090");
            }
        });

        // Обновить статус если уже подключено
        if (serverConnection.isConnected()) {
            lblStatus.setText("✅ Подключено");
            lblStatus.setStyle("-fx-text-fill: #27ae60;");
        }

        Button btnLogin = new Button("Вход");
        btnLogin.setPrefWidth(Double.MAX_VALUE);
        btnLogin.setPrefHeight(40);
        btnLogin.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; " +
                "-fx-background-color: #3498db; -fx-text-fill: white; -fx-cursor: hand;");
        btnLogin.setOnAction(e -> handleLogin(txtUsername.getText(), txtPassword.getText()));

        // Вход по Enter в поле пароля
        txtPassword.setOnAction(e -> handleLogin(txtUsername.getText(), txtPassword.getText()));

        form.getChildren().addAll(
                lblUsername, txtUsername,
                lblPassword, txtPassword,
                btnConnect, lblStatus,
                new Separator(),
                btnLogin
        );

        return form;
    }

    private void handleLogin(String username, String password) {
        if (!serverConnection.isConnected()) {
            showError("Сначала подключитесь к серверу");
            return;
        }
        if (username.trim().isEmpty() || password.isEmpty()) {
            showError("Введите логин и пароль");
            return;
        }

        try {
            Map<String, String> credentials = new HashMap<>();
            credentials.put("username", username.trim());
            credentials.put("password", password);

            Response response = serverConnection.sendCommand(Command.LOGIN, credentials);

            if (response != null && response.isOk() && response.getData() instanceof User) {
                User user = (User) response.getData();
                mainWindow.onLoginSuccess(user);
            } else {
                showError(response != null ? response.getMessage() : "Ошибка соединения");
            }
        } catch (Exception e) {
            showError("Ошибка авторизации: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Информация");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public Parent getView() {
        // Пересоздаём вьюху при каждом показе чтобы статус был актуальным
        initializeUI();
        return root;
    }
}