package com.stationery.client.util;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import com.stationery.protocol.Response;
import java.util.concurrent.CompletableFuture;

/**
 * Утилиты для работы с UI и асинхронными операциями.
 */
public class UIUtils {

    /**
     * Выполнить операцию в фоновом потоке и обновить UI в основном потоке
     */
    public static <T> void runAsync(
        CompletableFuture<T> task,
        java.util.function.Consumer<T> onSuccess,
        java.util.function.Consumer<Throwable> onError
    ) {
        task.thenAccept(result -> 
            Platform.runLater(() -> onSuccess.accept(result))
        ).exceptionally(e -> {
            Platform.runLater(() -> onError.accept(e));
            return null;
        });
    }

    /**
     * Показать результат операции на сервере
     */
    public static void handleResponse(Response response, String successMessage) {
        if (response.isOk()) {
            showInfo("Успех", successMessage);
        } else {
            showError("Ошибка", response.getMessage());
        }
    }

    /**
     * Показать диалог с ошибкой
     */
    public static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Показать диалог с информацией
     */
    public static void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Показать диалог с предупреждением
     */
    public static void showWarning(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Форматировать цену (руб.)
     */
    public static String formatPrice(java.math.BigDecimal price) {
        return String.format("%.2f руб.", price);
    }

    /**
     * Форматировать дату
     */
    public static String formatDate(java.time.LocalDateTime dateTime) {
        java.time.format.DateTimeFormatter formatter = 
            java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        return dateTime.format(formatter);
    }

    /**
     * Валидация текстового поля на число
     */
    public static boolean isValidNumber(String text) {
        try {
            Double.parseDouble(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Валидация текстового поля на целое число
     */
    public static boolean isValidInteger(String text) {
        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
