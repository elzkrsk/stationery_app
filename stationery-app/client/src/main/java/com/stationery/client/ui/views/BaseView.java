package com.stationery.client.ui.views;

import javafx.scene.Parent;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.User;

/**
 * Абстрактный базовый класс для всех представлений (View).
 */
public abstract class BaseView {
    protected ServerConnection serverConnection;
    protected User currentUser;

    public BaseView(ServerConnection serverConnection, User currentUser) {
        this.serverConnection = serverConnection;
        this.currentUser = currentUser;
    }

    /**
     * Вернуть корневой элемент представления
     */
    public abstract Parent getView();

    /**
     * Обновить данные представления с сервера
     */
    public abstract void refresh();

    /**
     * Показать сообщение об ошибке
     */
    protected void showError(String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
            javafx.scene.control.Alert.AlertType.ERROR
        );
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Показать информационное сообщение
     */
    protected void showInfo(String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
            javafx.scene.control.Alert.AlertType.INFORMATION
        );
        alert.setTitle("Информация");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Показать подтверждение
     */
    protected boolean showConfirmation(String message) {
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
            javafx.scene.control.Alert.AlertType.CONFIRMATION
        );
        alert.setTitle("Подтверждение");
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert.showAndWait()
            .map(result -> result == javafx.scene.control.ButtonType.OK)
            .orElse(false);
    }
}
