package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.*;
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

        HBox controls = new HBox(10);
        controls.setPadding(new Insets(10));
        controls.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        Button btnRefresh = new Button("Обновить");
        Button btnNewOrder = new Button("+ Новый заказ");
        btnNewOrder.setStyle("-fx-font-weight: bold;");

        btnRefresh.setOnAction(e -> refresh());
        btnNewOrder.setOnAction(e -> showCreateOrderDialog());

        // Отключаем кнопку для гостя
        if (currentUser.getRole() == User.Role.GUEST) {
            btnNewOrder.setDisable(true);
        }

        controls.getChildren().addAll(btnRefresh, btnNewOrder);

        table = createTable();
        lblStatus = new Label("Загрузка...");

        root.getChildren().addAll(title, controls, table, lblStatus);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private TableView<Order> createTable() {
        TableView<Order> tv = new TableView<>();

        TableColumn<Order, Integer> colId = new TableColumn<>("№ Заказа");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<Order, String> colCustomer = new TableColumn<>("Клиент");
        colCustomer.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getCustomerName()));
        colCustomer.setPrefWidth(220);

        TableColumn<Order, String> colDate = new TableColumn<>("Дата");
        colDate.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getOrderDate().toString()));

        TableColumn<Order, String> colTotal = new TableColumn<>("Сумма");
        colTotal.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(
                c.getValue().getTotal() + " руб."));

        tv.getColumns().addAll(colId, colCustomer, colDate, colTotal);
        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_ORDERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Order> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Order) list.add((Order) o);
            }
            table.setItems(list);
            lblStatus.setText("Заказов: " + list.size());
        } else {
            showError(r.getMessage());
        }
    }

    private void showCreateOrderDialog() {
        if (currentUser.getRole() == User.Role.GUEST) {
            showError("Гостевой аккаунт.\n\nСоздание заказов доступно только сотрудникам и администраторам.");
            return;
        }

        CreateOrderDialog dialog = new CreateOrderDialog(serverConnection);
        dialog.showAndWait().ifPresent(order -> {
            Response response = serverConnection.sendCommand(Command.CREATE_ORDER, order);
            if (response.isOk()) {
                showInfo("Заказ успешно создан!");
                refresh();
            } else {
                showError(response.getMessage());
            }
        });
    }

    @Override
    public Parent getView() {
        return root;
    }
}