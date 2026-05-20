package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Customer;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;

public class CustomersView extends BaseView {
    private VBox root;
    private TableView<Customer> table;
    private Label lblStatus;

    public CustomersView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление клиентами");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox controls = new HBox(10);
        controls.setPadding(new Insets(10));
        controls.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        Button btnRefresh = new Button("Обновить");
        Button btnAdd = new Button("+ Добавить");

        btnRefresh.setOnAction(e -> refresh());
        btnAdd.setOnAction(e -> handleAdd());
        if (currentUser.getRole() == User.Role.GUEST) btnAdd.setDisable(true);

        controls.getChildren().addAll(btnRefresh, btnAdd);

        table = createTable();
        lblStatus = new Label("Загрузка...");

        root.getChildren().addAll(title, controls, table, lblStatus);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private TableView<Customer> createTable() {
        TableView<Customer> tv = new TableView<>();

        TableColumn<Customer, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<Customer, String> colName = new TableColumn<>("ФИО");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getFullName()));
        colName.setPrefWidth(200);

        TableColumn<Customer, String> colPhone = new TableColumn<>("Телефон");
        colPhone.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPhone()));

        TableColumn<Customer, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getEmail()));

        TableColumn<Customer, String> colAddress = new TableColumn<>("Адрес");
        colAddress.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getAddress()));
        colAddress.setPrefWidth(250);

        TableColumn<Customer, Void> colActions = new TableColumn<>("Действия");
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Изм.");
            private final Button del = new Button("Удал.");
            {
                del.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                edit.setOnAction(e -> handleEdit(getTableRow().getItem()));
                del.setOnAction(e -> handleDelete(getTableRow().getItem()));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(new HBox(5, edit, del));
                }
            }
        });

        tv.getColumns().addAll(colId, colName, colPhone, colEmail, colAddress, colActions);
        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_CUSTOMERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Customer> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Customer) list.add((Customer) o);
            }
            table.setItems(list);
            lblStatus.setText("Клиентов: " + list.size());
        } else {
            showError(r.getMessage());
        }
    }

    private void handleAdd() {
        if (!hasPermission()) return;
        showCustomerDialog(null);
    }

    private void handleEdit(Customer c) {
        if (!hasPermission() || c == null) return;
        showCustomerDialog(c);
    }

    private void handleDelete(Customer c) {
        if (!hasPermission() || c == null) return;
        if (showConfirmation("Удалить клиента " + c.getFullName() + "?")) {
            Response r = serverConnection.sendCommand(Command.DELETE_CUSTOMER, c.getId());
            if (r.isOk()) {
                showInfo("Клиент удалён");
                refresh();
            } else showError(r.getMessage());
        }
    }

    private void showCustomerDialog(Customer customer) {
        Dialog<Customer> dialog = new Dialog<>();
        dialog.setTitle(customer == null ? "Новый клиент" : "Редактировать клиента");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName = new TextField(customer != null ? customer.getFullName() : "");
        TextField tfPhone = new TextField(customer != null ? customer.getPhone() : "");
        TextField tfEmail = new TextField(customer != null ? customer.getEmail() : "");
        TextField tfAddress = new TextField(customer != null ? customer.getAddress() : "");

        grid.addRow(0, new Label("ФИО:"), tfName);
        grid.addRow(1, new Label("Телефон:"), tfPhone);
        grid.addRow(2, new Label("Email:"), tfEmail);
        grid.addRow(3, new Label("Адрес:"), tfAddress);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Customer c = customer != null ? customer : new Customer();
                c.setFullName(tfName.getText());
                c.setPhone(tfPhone.getText());
                c.setEmail(tfEmail.getText());
                c.setAddress(tfAddress.getText());
                return c;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(c -> {
            Response r;
            if (customer == null) {
                r = serverConnection.sendCommand(Command.ADD_CUSTOMER, c);
            } else {
                r = serverConnection.sendCommand(Command.UPDATE_CUSTOMER, c);
            }
            if (r.isOk()) {
                showInfo("Сохранено");
                refresh();
            } else {
                showError(r.getMessage());
            }
        });
    }

    private boolean hasPermission() {
        if (currentUser.getRole() == User.Role.GUEST) {
            showError("Недостаточно прав");
            return false;
        }
        return true;
    }

    @Override
    public Parent getView() { return root; }
}