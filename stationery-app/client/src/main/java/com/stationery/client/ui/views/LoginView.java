package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import com.stationery.client.network.ServerConnection;
import com.stationery.client.ui.MainWindow;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import com.stationery.model.User;
import java.util.HashMap;
import java.util.Map;

/**
 * Представление для входа в систему.
 */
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
        root = new VBox();
        root.setAlignment(Pos.CENTER);
        root.setSpacing(20);
        root.setPadding(new Insets(50));
        root.setStyle("-fx-background-color: #ecf0f1;");

        // Заголовок
        Label title = new Label("Магазин канцтоваров");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        // Форма входа
        VBox form = createLoginForm();

        root.getChildren().addAll(title, form);
    }

    private VBox createLoginForm() {
        VBox form = new VBox();
        form.setSpacing(15);
        form.setPadding(new Insets(30));
        form.setStyle("-fx-border-color: #bdc3c7; -fx-border-radius: 5; " +
                     "-fx-background-color: white;");
        form.setMaxWidth(400);

        // Логин
        Label lblUsername = new Label("Логин:");
        lblUsername.setStyle("-fx-font-weight: bold;");
        TextField txtUsername = new TextField();
        txtUsername.setPromptText("Введите логин");
        txtUsername.setPrefHeight(35);

        // Пароль
        Label lblPassword = new Label("Пароль:");
        lblPassword.setStyle("-fx-font-weight: bold;");
        PasswordField txtPassword = new PasswordField();
        txtPassword.setPromptText("Введите пароль");
        txtPassword.setPrefHeight(35);

        // Кнопка входа
        Button btnLogin = new Button("Вход");
        btnLogin.setPrefWidth(Double.MAX_VALUE);
        btnLogin.setPrefHeight(40);
        btnLogin.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; " +
                         "-fx-background-color: #3498db; -fx-text-fill: white; " +
                         "-fx-cursor: hand;");
        btnLogin.setOnAction(e -> handleLogin(txtUsername.getText(), txtPassword.getText()));

        // Кнопка подключения к серверу
        Button btnConnect = new Button("Подключиться к серверу");
        btnConnect.setPrefWidth(Double.MAX_VALUE);
        btnConnect.setPrefHeight(35);
        btnConnect.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; " +
                           "-fx-cursor: hand;");
        btnConnect.setOnAction(e -> handleConnect());

        // Статус соединения
        Label lblStatus = new Label("Не подключено");
        lblStatus.setStyle("-fx-text-fill: #e74c3c;");

        form.getChildren().addAll(
            lblUsername, txtUsername,
            lblPassword, txtPassword,
            btnConnect, lblStatus,
            new Separator(),
            btnLogin
        );

        return form;
    }

    private void handleConnect() {
        if (!serverConnection.isConnected()) {
            if (serverConnection.connect()) {
                showInfo("Успешно подключено к серверу");
            } else {
                showError("Не удалось подключиться к серверу на localhost:9090");
            }
        } else {
            showInfo("Уже подключено к серверу");
        }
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
            // Создать объект для отправки на сервер
            Map<String, String> credentials = new HashMap<>();
            credentials.put("username", username);
            credentials.put("password", password);

            Response response = serverConnection.sendCommand(Command.LOGIN, credentials);

            if (response.isOk() && response.getData() instanceof User) {
                User user = (User) response.getData();
                showInfo("Успешно вошли в систему как " + user.getFullName());
                mainWindow.onLoginSuccess(user);
            } else {
                showError(response.getMessage());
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
        return root;
    }
}
