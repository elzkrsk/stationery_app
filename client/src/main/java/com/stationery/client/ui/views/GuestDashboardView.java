package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import com.stationery.client.network.ServerConnection;
import com.stationery.client.ui.MainWindow;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.HashMap;
import java.util.Map;

public class GuestDashboardView extends BaseView {

    private final MainWindow mainWindow;

    public GuestDashboardView(ServerConnection serverConnection, MainWindow mainWindow) {
        super(serverConnection, null);
        this.mainWindow = mainWindow;
    }

    @Override
    public Parent getView() {
        VBox root = new VBox(25);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(50));
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #f8fafc, #e0e7ef);");

        Label icon = new Label("🛒");
        icon.setFont(Font.font("Segoe UI", 85));
        icon.setTextFill(Color.web("#3b82f6"));

        Label title = new Label("Магазин Канцтоваров");
        title.setFont(Font.font("Segoe UI", FontWeight.BOLD, 32));
        title.setTextFill(Color.web("#1e2937"));

        Label subtitle = new Label("Гостевой режим");
        subtitle.setFont(Font.font("Segoe UI", 18));
        subtitle.setTextFill(Color.web("#64748b"));

        VBox buttonsBox = new VBox(12);
        buttonsBox.setAlignment(Pos.CENTER);
        buttonsBox.setMaxWidth(380);

        Button btnConnect = new Button("🔌 Подключиться к серверу");
        btnConnect.setStyle("-fx-font-size: 15px; -fx-padding: 12 25; -fx-background-color: #10b981; -fx-text-fill: white;");
        btnConnect.setMaxWidth(Double.MAX_VALUE);
        btnConnect.setOnAction(e -> handleConnect());

        Button btnLogin = new Button("Войти в систему");
        btnLogin.setStyle("-fx-font-size: 16px; -fx-padding: 12 35; -fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold;");
        btnLogin.setMaxWidth(Double.MAX_VALUE);
        btnLogin.setOnAction(e -> mainWindow.showLoginScreen());

        Button btnGuest = new Button("Войти как гость");
        btnGuest.setStyle("-fx-font-size: 16px; -fx-padding: 12 35; -fx-background-color: #64748b; -fx-text-fill: white; -fx-font-weight: bold;");
        btnGuest.setMaxWidth(Double.MAX_VALUE);
        btnGuest.setOnAction(e -> loginAsGuest());

        Button btnRegister = new Button("Зарегистрироваться");
        btnRegister.setStyle("-fx-font-size: 15px; -fx-padding: 12 30; -fx-background-color: #8b5cf6; -fx-text-fill: white;");
        btnRegister.setMaxWidth(Double.MAX_VALUE);
        btnRegister.setOnAction(e -> mainWindow.showRegisterScreen());

        buttonsBox.getChildren().addAll(btnConnect, btnLogin, btnGuest, btnRegister);

        root.getChildren().addAll(icon, title, subtitle, buttonsBox);

        return root;
    }

    private void handleConnect() {
        if (serverConnection.isConnected()) {
            showInfo("✅ Уже подключено к серверу");
            return;
        }
        if (serverConnection.connect()) {
            showInfo("✅ Подключено к серверу успешно!");
        } else {
            showError("Не удалось подключиться.\nУбедитесь, что сервер запущен на порту 9090.");
        }
    }

    private void loginAsGuest() {
        if (!serverConnection.isConnected()) {
            showError("Сначала подключитесь к серверу");
            return;
        }

        try {
            Map<String, String> credentials = new HashMap<>();
            credentials.put("username", "guest");
            credentials.put("password", "guest");

            Response response = serverConnection.sendCommand(Command.LOGIN, credentials);

            if (response.isOk() && response.getData() instanceof User) {
                User guestUser = (User) response.getData();
                showInfo(" Вы вошли как Гость");

                // Важно! Переключаем главное окно в режим залогиненного пользователя
                if (mainWindow != null) {
                    mainWindow.onLoginSuccess(guestUser);
                }
            } else {
                showError(response.getMessage() != null ? response.getMessage() : "Ошибка входа");
            }
        } catch (Exception e) {
            showError("Ошибка входа: " + e.getMessage());
        }
    }

    @Override
    public void refresh() {}
}