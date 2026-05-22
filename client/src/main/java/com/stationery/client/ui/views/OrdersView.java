package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Order;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;

public class OrdersView extends BaseView {
    private VBox root;
    private TableView<Order> table;
    private Label lblStatus;

    public OrdersView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление заказами");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox controls = createControlPanel();
        table = createTable();
        lblStatus = new Label("Загрузка...");
        lblStatus.setStyle("-fx-text-fill: #7f8c8d;");

        root.getChildren().addAll(title, controls, table, lblStatus);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private HBox createControlPanel() {
        HBox panel = new HBox(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        Button btnRefresh = new Button("Обновить");
        btnRefresh.setStyle("-fx-padding: 8px 15px;");
        btnRefresh.setOnAction(e -> refresh());
        panel.getChildren().add(btnRefresh);

        // Кнопка создания заказа — EMPLOYEE и ADMIN
        if (currentUser.getRole() != User.Role.GUEST) {
            Button btnNew = new Button("+ Новый заказ");
            btnNew.setStyle("-fx-padding: 8px 15px; -fx-background-color: #27ae60; " +
                    "-fx-text-fill: white; -fx-font-weight: bold;");
            btnNew.setOnAction(e -> showCreateOrderDialog());
            panel.getChildren().add(btnNew);
        }

        return panel;
    }

    private TableView<Order> createTable() {
        TableView<Order> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Order, Integer> colId = new TableColumn<>("№ Заказа");
        colId.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        colId.setPrefWidth(80);

        TableColumn<Order, String> colCustomer = new TableColumn<>("Клиент");
        colCustomer.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getCustomerName()));
        colCustomer.setPrefWidth(220);

        TableColumn<Order, String> colDate = new TableColumn<>("Дата");
        colDate.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        c.getValue().getOrderDate().toString()));
        colDate.setPrefWidth(100);

        TableColumn<Order, String> colTotal = new TableColumn<>("Сумма");
        colTotal.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        c.getValue().getTotal() + " руб."));
        colTotal.setPrefWidth(100);

        tv.getColumns().addAll(colId, colCustomer, colDate, colTotal);

        // Колонка просмотра деталей — EMPLOYEE и ADMIN
        if (currentUser.getRole() != User.Role.GUEST) {
            TableColumn<Order, Void> colActions = new TableColumn<>("Действия");
            colActions.setPrefWidth(120);
            colActions.setCellFactory(col -> new TableCell<>() {
                private final Button btnView = new Button("📋 Детали");

                {
                    btnView.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnView.setOnAction(e -> {
                        Order o = getTableRow().getItem();
                        if (o != null) showOrderDetails(o);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        setGraphic(btnView);
                    }
                }
            });
            tv.getColumns().add(colActions);
        }

        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_ORDERS);
        if (r != null && r.isOk() && r.getData() instanceof List) {
            ObservableList<Order> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData())
                if (o instanceof Order) list.add((Order) o);
            table.setItems(list);
            lblStatus.setText("Заказов: " + list.size());
        } else {
            lblStatus.setText("Ошибка загрузки");
            if (r != null) showError(r.getMessage());
        }
    }

    private void showOrderDetails(Order order) {
        Response r = serverConnection.sendCommand(Command.GET_ORDER_ITEMS, order.getId());
        if (r == null || !r.isOk()) {
            showError(r != null ? r.getMessage() : "Ошибка соединения");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Детали заказа #" + order.getId());
        alert.setHeaderText("Клиент: " + order.getCustomerName() +
                " | Дата: " + order.getOrderDate() +
                " | Сумма: " + order.getTotal() + " руб.");

        StringBuilder sb = new StringBuilder();
        if (r.getData() instanceof List) {
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof com.stationery.model.OrderItem item) {
                    sb.append(String.format("• %s  x%d  @ %.2f руб. = %.2f руб.%n",
                            item.getProductName(),
                            item.getQuantity(),
                            item.getPrice(),
                            item.getSubtotal()));
                }
            }
        }
        if (sb.isEmpty()) sb.append("Позиции не найдены");

        alert.setContentText(sb.toString());
        alert.showAndWait();
    }

    private void showCreateOrderDialog() {
        CreateOrderDialog dialog = new CreateOrderDialog(serverConnection);
        dialog.showAndWait().ifPresent(order -> {
            Response r = serverConnection.sendCommand(Command.CREATE_ORDER, order);
            if (r != null && r.isOk()) {
                showInfo("Заказ успешно создан!");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    @Override
    public Parent getView() { return root; }
}