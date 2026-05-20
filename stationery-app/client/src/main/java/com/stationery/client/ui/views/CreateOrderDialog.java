package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.*;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CreateOrderDialog extends Dialog<Order> {

    private final ServerConnection serverConnection;
    private ComboBox<Customer> customerCombo;
    private TableView<Product> productTable;
    private TableView<OrderItem> orderItemsTable;
    private Label totalLabel = new Label("Итого: 0.00 руб.");

    private final ObservableList<OrderItem> orderItems = FXCollections.observableArrayList();

    public CreateOrderDialog(ServerConnection serverConnection) {
        this.serverConnection = serverConnection;
        setTitle("Создание нового заказа");
        setHeaderText("Заполните данные заказа");

        DialogPane dialogPane = getDialogPane();
        dialogPane.getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox content = createContent();
        dialogPane.setContent(content);

        setResultConverter(button -> {
            if (button == ButtonType.OK) {
                Customer selectedCustomer = customerCombo.getValue();
                if (selectedCustomer == null || orderItems.isEmpty()) {
                    showError("Выберите клиента и добавьте хотя бы один товар");
                    return null;
                }

                Order order = new Order(selectedCustomer.getId(), LocalDate.now());
                order.setItems(new ArrayList<>(orderItems));
                order.recalculateTotal();
                return order;
            }
            return null;
        });
    }

    private VBox createContent() {
        VBox vbox = new VBox(15);
        vbox.setPadding(new Insets(15));

        // Выбор клиента
        HBox customerBox = new HBox(10);
        customerBox.getChildren().add(new Label("Клиент:"));
        customerCombo = new ComboBox<>();
        loadCustomers();
        customerCombo.setPrefWidth(400);
        customerBox.getChildren().add(customerCombo);

        // Товары
        Label lblProducts = new Label("Доступные товары:");
        productTable = createProductTable();

        HBox addPanel = new HBox(10);
        Spinner<Integer> quantitySpinner = new Spinner<>(1, 100, 1);
        quantitySpinner.setEditable(true);
        Button btnAddItem = new Button("➕ Добавить в заказ");
        btnAddItem.setOnAction(e -> addItemToOrder(quantitySpinner.getValue()));

        addPanel.getChildren().addAll(new Label("Количество:"), quantitySpinner, btnAddItem);

        // Состав заказа
        Label lblOrder = new Label("Состав заказа:");
        orderItemsTable = createOrderItemsTable();

        Button btnRemoveItem = new Button("🗑 Удалить позицию");
        btnRemoveItem.setOnAction(e -> removeSelectedItem());

        HBox totalBox = new HBox(totalLabel);
        totalBox.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        vbox.getChildren().addAll(
                customerBox,
                lblProducts, productTable, addPanel,
                lblOrder, orderItemsTable, btnRemoveItem,
                totalBox
        );

        return vbox;
    }

    private void loadCustomers() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_CUSTOMERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Customer> customers = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Customer) customers.add((Customer) o);
            }
            customerCombo.setItems(customers);
        }
    }

    private TableView<Product> createProductTable() {
        TableView<Product> table = new TableView<>();
        Response r = serverConnection.sendCommand(Command.GET_ALL_PRODUCTS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Product> products = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Product) products.add((Product) o);
            }
            table.setItems(products);
        }

        TableColumn<Product, String> colName = new TableColumn<>("Товар");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(250);

        TableColumn<Product, BigDecimal> colPrice = new TableColumn<>("Цена");
        colPrice.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));

        TableColumn<Product, Integer> colStock = new TableColumn<>("Остаток");
        colStock.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getStock()));

        table.getColumns().addAll(colName, colPrice, colStock);
        return table;
    }

    private TableView<OrderItem> createOrderItemsTable() {
        TableView<OrderItem> table = new TableView<>();
        table.setItems(orderItems);

        TableColumn<OrderItem, String> colProduct = new TableColumn<>("Товар");
        colProduct.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getProductName()));
        colProduct.setPrefWidth(250);

        TableColumn<OrderItem, Integer> colQty = new TableColumn<>("Кол-во");
        colQty.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getQuantity()));

        TableColumn<OrderItem, BigDecimal> colPrice = new TableColumn<>("Цена");
        colPrice.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));

        TableColumn<OrderItem, BigDecimal> colSum = new TableColumn<>("Сумма");
        colSum.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getSubtotal()));

        table.getColumns().addAll(colProduct, colQty, colPrice, colSum);
        return table;
    }

    private void addItemToOrder(int quantity) {
        Product selected = productTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Выберите товар из таблицы");
            return;
        }
        if (selected.getStock() < quantity) {
            showError("Недостаточно товара на складе! Доступно: " + selected.getStock());
            return;
        }

        OrderItem item = new OrderItem(
                0,                          // orderId
                selected.getId(),           // productId
                quantity,                   // quantity
                selected.getPrice()         // price
        );
        item.setProductName(selected.getName());

        orderItems.add(item);
        updateTotal();
    }

    private void removeSelectedItem() {
        OrderItem selected = orderItemsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            orderItems.remove(selected);
            updateTotal();
        }
    }

    private void updateTotal() {
        BigDecimal total = orderItems.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalLabel.setText(String.format("Итого: %.2f руб.", total));
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setContentText(message);
        alert.showAndWait();
    }
}