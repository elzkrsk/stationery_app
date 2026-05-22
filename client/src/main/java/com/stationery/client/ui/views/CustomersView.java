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
import java.util.Optional;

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

        // Кнопка добавления — EMPLOYEE и ADMIN
        if (currentUser.getRole() != User.Role.GUEST) {
            Button btnAdd = new Button("+ Добавить клиента");
            btnAdd.setStyle("-fx-padding: 8px 15px; -fx-background-color: #27ae60; -fx-text-fill: white;");
            btnAdd.setOnAction(e -> showCustomerDialog(null));
            panel.getChildren().add(btnAdd);
        }

        return panel;
    }

    private TableView<Customer> createTable() {
        TableView<Customer> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Customer, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        colId.setPrefWidth(50);

        TableColumn<Customer, String> colName = new TableColumn<>("ФИО");
        colName.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getFullName()));
        colName.setPrefWidth(200);

        TableColumn<Customer, String> colPhone = new TableColumn<>("Телефон");
        colPhone.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPhone()));
        colPhone.setPrefWidth(130);

        TableColumn<Customer, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getEmail()));
        colEmail.setPrefWidth(160);

        TableColumn<Customer, String> colAddress = new TableColumn<>("Адрес");
        colAddress.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getAddress()));
        colAddress.setPrefWidth(220);

        tv.getColumns().addAll(colId, colName, colPhone, colEmail, colAddress);

        // Колонка действий — EMPLOYEE (только редактирование) и ADMIN (редактирование + удаление)
        if (currentUser.getRole() != User.Role.GUEST) {
            TableColumn<Customer, Void> colActions = new TableColumn<>("Действия");
            colActions.setPrefWidth(180);
            colActions.setCellFactory(col -> new TableCell<>() {
                private final Button btnEdit = new Button("✏ Изменить");
                private final Button btnDel  = new Button("🗑 Удалить");

                {
                    btnEdit.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnDel.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnEdit.setOnAction(e -> {
                        Customer c = getTableRow().getItem();
                        if (c != null) showCustomerDialog(c);
                    });
                    btnDel.setOnAction(e -> {
                        Customer c = getTableRow().getItem();
                        if (c != null) handleDelete(c);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow().getItem() == null) {
                        setGraphic(null);
                        return;
                    }
                    HBox box = new HBox(5, btnEdit);
                    // Кнопка удаления — только ADMIN
                    if (currentUser.getRole() == User.Role.ADMIN) {
                        box.getChildren().add(btnDel);
                    }
                    setGraphic(box);
                }
            });
            tv.getColumns().add(colActions);
        }

        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_CUSTOMERS);
        if (r != null && r.isOk() && r.getData() instanceof List) {
            ObservableList<Customer> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData())
                if (o instanceof Customer) list.add((Customer) o);
            table.setItems(list);
            lblStatus.setText("Клиентов: " + list.size());
        } else {
            lblStatus.setText("Ошибка загрузки");
            if (r != null) showError(r.getMessage());
        }
    }

    private void handleDelete(Customer c) {
        if (showConfirmation("Удалить клиента «" + c.getFullName() + "»?")) {
            Response r = serverConnection.sendCommand(Command.DELETE_CUSTOMER, c.getId());
            if (r != null && r.isOk()) {
                showInfo("Клиент удалён");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        }
    }

    private void showCustomerDialog(Customer customer) {
        Dialog<Customer> dialog = new Dialog<>();
        dialog.setTitle(customer == null ? "Новый клиент" : "Редактировать клиента");
        dialog.setHeaderText(customer == null ? "Заполните данные клиента" : "Измените данные клиента");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName    = new TextField(customer != null ? customer.getFullName() : "");
        TextField tfPhone   = new TextField(customer != null ? customer.getPhone()    : "");
        TextField tfEmail   = new TextField(customer != null ? customer.getEmail()    : "");
        TextField tfAddress = new TextField(customer != null ? customer.getAddress()  : "");

        tfName.setPrefWidth(250);
        tfPhone.setPrefWidth(250);
        tfEmail.setPrefWidth(250);
        tfAddress.setPrefWidth(250);

        grid.addRow(0, new Label("ФИО:"),     tfName);
        grid.addRow(1, new Label("Телефон:"), tfPhone);
        grid.addRow(2, new Label("Email:"),   tfEmail);
        grid.addRow(3, new Label("Адрес:"),   tfAddress);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Customer c = customer != null ? customer : new Customer();
                c.setFullName(tfName.getText().trim());
                c.setPhone(tfPhone.getText().trim());
                c.setEmail(tfEmail.getText().trim());
                c.setAddress(tfAddress.getText().trim());
                return c;
            }
            return null;
        });

        Optional<Customer> result = dialog.showAndWait();
        result.ifPresent(c -> {
            Command cmd = customer == null ? Command.ADD_CUSTOMER : Command.UPDATE_CUSTOMER;
            Response r  = serverConnection.sendCommand(cmd, c);
            if (r != null && r.isOk()) {
                showInfo(customer == null ? "Клиент добавлен" : "Клиент обновлён");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    @Override
    public Parent getView() { return root; }
}