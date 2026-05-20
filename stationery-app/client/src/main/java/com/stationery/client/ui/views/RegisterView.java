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
        VBox root = new VBox(25);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(40));
        root.setStyle("-fx-background-color: #f8fafc;");

        Label title = new Label("Регистрация");
        title.setFont(javafx.scene.text.Font.font("Segoe UI", javafx.scene.text.FontWeight.BOLD, 26));

        Label subtitle = new Label("Создание нового аккаунта");
        subtitle.setStyle("-fx-text-fill: #64748b;");

        GridPane form = new GridPane();
        form.setHgap(15);
        form.setVgap(15);
        form.setAlignment(Pos.CENTER);

        TextField tfUsername = new TextField();
        tfUsername.setPromptText("Придумайте логин");
        tfUsername.setPrefWidth(320);

        PasswordField tfPassword = new PasswordField();
        tfPassword.setPromptText("Придумайте пароль");

        TextField tfFullName = new TextField();
        tfFullName.setPromptText("Ваше ФИО");

        Button btnRegister = new Button("Зарегистрироваться");
        btnRegister.setStyle("-fx-font-size: 16px; -fx-padding: 12 40; " +
                "-fx-background-color: #8b5cf6; -fx-text-fill: white; -fx-font-weight: bold;");

        Button btnBack = new Button("← Вернуться ко входу");
        btnBack.setOnAction(e -> mainWindow.showLoginScreen());

        form.addRow(0, new Label("Логин:"), tfUsername);
        form.addRow(1, new Label("Пароль:"), tfPassword);
        form.addRow(2, new Label("ФИО:"), tfFullName);

        VBox box = new VBox(20, title, subtitle, form, btnRegister, btnBack);
        box.setAlignment(Pos.CENTER);

        btnRegister.setOnAction(e -> handleRegister(
                tfUsername.getText().trim(),
                tfPassword.getText(),
                tfFullName.getText().trim()
        ));

        root.getChildren().add(box);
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
            showError("Сначала подключитесь к серверу");
            return;
        }

        try {
            // По умолчанию регистрируем как EMPLOYEE
            User newUser = new User(username, password, fullName, User.Role.EMPLOYEE);

            Response response = serverConnection.sendCommand(Command.ADD_USER, newUser);

            if (response.isOk()) {
                showInfo("Регистрация прошла успешно!\n\nТеперь вы можете войти в систему.");
                mainWindow.showLoginScreen();
            } else {
                showError(response.getMessage() != null ? response.getMessage() : "Ошибка регистрации");
            }
        } catch (Exception ex) {
            showError("Ошибка при регистрации: " + ex.getMessage());
        }
    }

    @Override
    public void refresh() {}
}