package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import com.stationery.client.network.ServerConnection;
import com.stationery.client.ui.MainWindow;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;

public class RegisterView extends BaseView {

    private final MainWindow mainWindow;

    public RegisterView(MainWindow mainWindow, ServerConnection serverConnection) {
        super(serverConnection, null);
        this.mainWindow = mainWindow;
    }

    @Override
    public Parent getView() {
        VBox root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(50));
        root.setStyle("-fx-background-color: #f8fafc;");

        Label title = new Label("Регистрация");
        title.setFont(javafx.scene.text.Font.font(
                "Segoe UI", javafx.scene.text.FontWeight.BOLD, 26));

        Label subtitle = new Label("Создание нового аккаунта");
        subtitle.setStyle("-fx-text-fill: #64748b;");

        // Форма
        VBox form = new VBox(15);
        form.setPadding(new Insets(30));
        form.setMaxWidth(420);
        form.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 8; -fx-background-radius: 8;");

        TextField tfUsername = new TextField();
        tfUsername.setPromptText("Придумайте логин");
        tfUsername.setPrefHeight(38);

        PasswordField tfPassword = new PasswordField();
        tfPassword.setPromptText("Придумайте пароль (мин. 3 символа)");
        tfPassword.setPrefHeight(38);

        TextField tfFullName = new TextField();
        tfFullName.setPromptText("Ваше ФИО");
        tfFullName.setPrefHeight(38);

        form.getChildren().addAll(
                new Label("Логин:"),   tfUsername,
                new Label("Пароль:"),  tfPassword,
                new Label("ФИО:"),     tfFullName
        );

        // Кнопка регистрации
        Button btnRegister = new Button("Зарегистрироваться");
        btnRegister.setMaxWidth(420);
        btnRegister.setPrefHeight(42);
        btnRegister.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; " +
                "-fx-background-color: #8b5cf6; -fx-text-fill: white; " +
                "-fx-background-radius: 8; -fx-cursor: hand;");
        btnRegister.setOnAction(e -> handleRegister(
                tfUsername.getText().trim(),
                tfPassword.getText(),
                tfFullName.getText().trim()
        ));

        // Кнопка возврата в ГЛАВНОЕ МЕНЮ (не на экран входа)
        Button btnBack = new Button("← Главное меню");
        btnBack.setStyle("-fx-font-size: 13px; -fx-padding: 8 20; " +
                "-fx-background-color: transparent; -fx-text-fill: #64748b; " +
                "-fx-cursor: hand; -fx-underline: true;");
        btnBack.setOnAction(e -> mainWindow.showGuestDashboard());

        root.getChildren().addAll(title, subtitle, form, btnRegister, btnBack);
        return root;
    }

    private void handleRegister(String username, String password, String fullName) {
        if (username.isEmpty() || password.isEmpty() || fullName.isEmpty()) {
            showError("Все поля обязательны для заполнения");
            return;
        }
        if (password.length() < 3) {
            showError("Пароль должен содержать минимум 3 символа");
            return;
        }
        if (!serverConnection.isConnected()) {
            showError("Сначала подключитесь к серверу.\nВернитесь в главное меню и нажмите «Подключиться к серверу».");
            return;
        }

        User newUser = new User(username, password, fullName, User.Role.EMPLOYEE);
        Response response = serverConnection.sendCommand(Command.REGISTER, newUser);

        if (response != null && response.isOk()) {
            showInfo("Регистрация прошла успешно!\nТеперь вы можете войти в систему.");
            mainWindow.showLoginScreen(); // после успешной регистрации → на экран входа
        } else {
            showError(response != null ? response.getMessage() : "Ошибка соединения");
        }
    }

    @Override
    public void refresh() {}
}