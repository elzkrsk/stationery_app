package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.Scene;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.*;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Диалог создания заказа — полноценное перетаскиваемое окно.
 * Заменяет стандартный Dialog который не масштабируется.
 */
public class CreateOrderDialog extends Dialog<Order> {

    private final ServerConnection serverConnection;

    private ComboBox<Customer>    customerCombo;
    private TableView<Product>    productTable;
    private TableView<OrderItem>  orderItemsTable;
    private Spinner<Integer>      quantitySpinner;
    private Label                 totalLabel;

    private final ObservableList<Product>   allProducts = FXCollections.observableArrayList();
    private final ObservableList<OrderItem> orderItems  = FXCollections.observableArrayList();

    public CreateOrderDialog(ServerConnection serverConnection) {
        this.serverConnection = serverConnection;

        setTitle("Создание нового заказа");
        setHeaderText(null);
        setResizable(true); // ← разрешить изменение размера

        // Минимальный размер окна
        Stage stage = (Stage) getDialogPane().getScene().getWindow();
        stage.setMinWidth(800);
        stage.setMinHeight(650);
        getDialogPane().setPrefSize(900, 700);

        getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // Переименовать кнопки
        Button okBtn = (Button) getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setText("✅ Создать заказ");
        okBtn.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 8 20;");

        Button cancelBtn = (Button) getDialogPane().lookupButton(ButtonType.CANCEL);
        cancelBtn.setText("Отмена");

        // Заблокировать OK пока нет товаров
        okBtn.setDisable(true);
        orderItems.addListener((javafx.collections.ListChangeListener<OrderItem>) c ->
                okBtn.setDisable(orderItems.isEmpty() || customerCombo.getValue() == null));

        getDialogPane().setContent(buildContent());
        loadData();

        setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Customer customer = customerCombo.getValue();
                if (customer == null) {
                    showError("Выберите клиента");
                    return null;
                }
                if (orderItems.isEmpty()) {
                    showError("Добавьте хотя бы один товар в заказ");
                    return null;
                }
                Order order = new Order(customer.getId(), LocalDate.now());
                order.setCustomerName(customer.getFullName());
                order.setItems(new ArrayList<>(orderItems));
                order.recalculateTotal();
                return order;
            }
            return null;
        });
    }

    private VBox buildContent() {
        VBox root = new VBox(12);
        root.setPadding(new Insets(15));

        // ── Клиент ──
        HBox customerRow = new HBox(10);
        customerRow.setAlignment(Pos.CENTER_LEFT);
        Label lblCustomer = new Label("Клиент:");
        lblCustomer.setStyle("-fx-font-weight: bold;");
        customerCombo = new ComboBox<>();
        customerCombo.setPromptText("Выберите клиента...");
        customerCombo.setPrefWidth(350);
        customerCombo.valueProperty().addListener((obs, o, n) -> {
            Button ok = (Button) getDialogPane().lookupButton(ButtonType.OK);
            ok.setDisable(orderItems.isEmpty() || n == null);
        });
        customerRow.getChildren().addAll(lblCustomer, customerCombo);

        // ── Таблица товаров ──
        Label lblProducts = new Label("Доступные товары:");
        lblProducts.setStyle("-fx-font-weight: bold;");

        productTable = buildProductTable();
        VBox.setVgrow(productTable, Priority.ALWAYS);
        productTable.setPrefHeight(220);

        // ── Панель добавления ──
        HBox addPanel = new HBox(10);
        addPanel.setAlignment(Pos.CENTER_LEFT);
        addPanel.setPadding(new Insets(5, 0, 5, 0));

        quantitySpinner = new Spinner<>(1, 9999, 1);
        quantitySpinner.setEditable(true);
        quantitySpinner.setPrefWidth(100);

        Button btnAdd = new Button("+ Добавить в заказ");
        btnAdd.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; " +
                "-fx-font-weight: bold; -fx-padding: 7 15;");
        btnAdd.setOnAction(e -> handleAddItem());

        // Двойной клик по товару тоже добавляет
        productTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) handleAddItem();
        });

        addPanel.getChildren().addAll(
                new Label("Количество:"), quantitySpinner, btnAdd,
                new Label("  (или двойной клик по товару)")
        );

        // ── Таблица состава заказа ──
        Label lblOrder = new Label("Состав заказа:");
        lblOrder.setStyle("-fx-font-weight: bold;");

        orderItemsTable = buildOrderItemsTable();
        orderItemsTable.setPrefHeight(180);
        VBox.setVgrow(orderItemsTable, Priority.ALWAYS);

        // ── Кнопки управления составом ──
        HBox orderControls = new HBox(10);
        orderControls.setAlignment(Pos.CENTER_LEFT);

        Button btnRemove = new Button("🗑 Удалить позицию");
        btnRemove.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 6 12;");
        btnRemove.setOnAction(e -> handleRemoveItem());

        Button btnChangeQty = new Button("✏ Изменить количество");
        btnChangeQty.setStyle("-fx-background-color: #f39c12; -fx-text-fill: white; -fx-padding: 6 12;");
        btnChangeQty.setOnAction(e -> handleChangeQuantity());

        Button btnClear = new Button("🗑 Очистить всё");
        btnClear.setStyle("-fx-background-color: #95a5a6; -fx-text-fill: white; -fx-padding: 6 12;");
        btnClear.setOnAction(e -> {
            orderItems.clear();
            updateTotal();
        });

        orderControls.getChildren().addAll(btnRemove, btnChangeQty, btnClear);

        // ── Итог ──
        totalLabel = new Label("Итого: 0.00 руб.");
        totalLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27ae60;");
        HBox totalBox = new HBox(totalLabel);
        totalBox.setAlignment(Pos.CENTER_RIGHT);
        totalBox.setPadding(new Insets(5, 0, 0, 0));

        root.getChildren().addAll(
                customerRow,
                new Separator(),
                lblProducts, productTable,
                addPanel,
                new Separator(),
                lblOrder, orderItemsTable,
                orderControls,
                totalBox
        );

        return root;
    }

    private TableView<Product> buildProductTable() {
        TableView<Product> table = new TableView<>(allProducts);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Загрузка товаров..."));

        TableColumn<Product, String> colName = new TableColumn<>("Товар");
        colName.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(300);

        TableColumn<Product, String> colCat = new TableColumn<>("Категория");
        colCat.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getCategoryName()));
        colCat.setPrefWidth(150);

        TableColumn<Product, BigDecimal> colPrice = new TableColumn<>("Цена");
        colPrice.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));
        colPrice.setPrefWidth(80);

        TableColumn<Product, Integer> colStock = new TableColumn<>("Остаток");
        colStock.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getStock()));
        colStock.setPrefWidth(80);

        // Подсветить товары с нулевым остатком красным
        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else if (item.getStock() == 0) {
                    setStyle("-fx-background-color: #fde8e8;");
                } else {
                    setStyle("");
                }
            }
        });

        table.getColumns().addAll(colName, colCat, colPrice, colStock);
        return table;
    }

    private TableView<OrderItem> buildOrderItemsTable() {
        TableView<OrderItem> table = new TableView<>(orderItems);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Заказ пуст — добавьте товары"));

        TableColumn<OrderItem, String> colName = new TableColumn<>("Товар");
        colName.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getProductName()));
        colName.setPrefWidth(280);

        TableColumn<OrderItem, Integer> colQty = new TableColumn<>("Кол-во");
        colQty.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getQuantity()));
        colQty.setPrefWidth(70);

        TableColumn<OrderItem, BigDecimal> colPrice = new TableColumn<>("Цена");
        colPrice.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));
        colPrice.setPrefWidth(80);

        TableColumn<OrderItem, BigDecimal> colSum = new TableColumn<>("Сумма");
        colSum.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getSubtotal()));
        colSum.setPrefWidth(90);

        table.getColumns().addAll(colName, colQty, colPrice, colSum);
        return table;
    }

    private void loadData() {
        // Загрузить клиентов
        Response rc = serverConnection.sendCommand(Command.GET_ALL_CUSTOMERS);
        if (rc != null && rc.isOk() && rc.getData() instanceof List) {
            ObservableList<Customer> customers = FXCollections.observableArrayList();
            for (Object o : (List<?>) rc.getData())
                if (o instanceof Customer) customers.add((Customer) o);
            customerCombo.setItems(customers);
        }

        // Загрузить товары
        Response rp = serverConnection.sendCommand(Command.GET_ALL_PRODUCTS);
        if (rp != null && rp.isOk() && rp.getData() instanceof List) {
            for (Object o : (List<?>) rp.getData())
                if (o instanceof Product) allProducts.add((Product) o);
        }
    }

    private void handleAddItem() {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите товар из таблицы");
            return;
        }
        int qty = quantitySpinner.getValue();
        if (selected.getStock() < qty) {
            showError("Недостаточно товара на складе!\nДоступно: " + selected.getStock());
            return;
        }

        // Если товар уже в заказе — увеличить количество
        for (OrderItem item : orderItems) {
            if (item.getProductId() == selected.getId()) {
                int newQty = item.getQuantity() + qty;
                if (newQty > selected.getStock()) {
                    showError("Недостаточно товара! Максимум: " + selected.getStock());
                    return;
                }
                item.setQuantity(newQty);
                orderItemsTable.refresh();
                updateTotal();
                return;
            }
        }

        // Новая позиция
        OrderItem item = new OrderItem(0, selected.getId(), qty, selected.getPrice());
        item.setProductName(selected.getName());
        orderItems.add(item);
        updateTotal();
    }

    private void handleRemoveItem() {
        OrderItem selected = orderItemsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите позицию для удаления");
            return;
        }
        orderItems.remove(selected);
        updateTotal();
    }

    private void handleChangeQuantity() {
        OrderItem selected = orderItemsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите позицию для изменения количества");
            return;
        }

        // Найти максимальный остаток для этого товара
        int maxStock = allProducts.stream()
                .filter(p -> p.getId() == selected.getProductId())
                .findFirst()
                .map(Product::getStock)
                .orElse(9999);

        TextInputDialog dialog = new TextInputDialog(String.valueOf(selected.getQuantity()));
        dialog.setTitle("Изменить количество");
        dialog.setHeaderText("Товар: " + selected.getProductName());
        dialog.setContentText("Новое количество (макс. " + maxStock + "):");

        dialog.showAndWait().ifPresent(input -> {
            try {
                int newQty = Integer.parseInt(input.trim());
                if (newQty <= 0) {
                    showError("Количество должно быть больше нуля");
                    return;
                }
                if (newQty > maxStock) {
                    showError("Недостаточно товара на складе! Максимум: " + maxStock);
                    return;
                }
                selected.setQuantity(newQty);
                orderItemsTable.refresh();
                updateTotal();
            } catch (NumberFormatException e) {
                showError("Введите корректное число");
            }
        });
    }

    private void updateTotal() {
        BigDecimal total = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText(String.format("Итого: %.2f руб.", total));
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Ошибка");
        a.showAndWait();
    }
}