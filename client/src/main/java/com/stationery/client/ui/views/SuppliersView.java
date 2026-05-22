package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Supplier;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;
import java.util.Optional;

public class SuppliersView extends BaseView {
    private VBox root;
    private TableView<Supplier> table;
    private Label lblStatus;

    public SuppliersView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление поставщиками");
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

        // Кнопка добавления — только ADMIN
        if (currentUser.getRole() == User.Role.ADMIN) {
            Button btnAdd = new Button("+ Добавить");
            btnAdd.setStyle("-fx-padding: 8px 15px; -fx-background-color: #27ae60; -fx-text-fill: white;");
            btnAdd.setOnAction(e -> showDialog(null));
            panel.getChildren().add(btnAdd);
        }

        return panel;
    }

    private TableView<Supplier> createTable() {
        TableView<Supplier> tv = new TableView<>();
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Supplier, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        colId.setPrefWidth(50);

        TableColumn<Supplier, String> colName = new TableColumn<>("Название");
        colName.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(180);

        TableColumn<Supplier, String> colPhone = new TableColumn<>("Телефон");
        colPhone.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPhone()));
        colPhone.setPrefWidth(130);

        TableColumn<Supplier, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getEmail()));
        colEmail.setPrefWidth(160);

        TableColumn<Supplier, String> colAddress = new TableColumn<>("Адрес");
        colAddress.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getAddress()));
        colAddress.setPrefWidth(220);

        tv.getColumns().addAll(colId, colName, colPhone, colEmail, colAddress);

        // Колонка действий — только ADMIN
        if (currentUser.getRole() == User.Role.ADMIN) {
            TableColumn<Supplier, Void> colActions = new TableColumn<>("Действия");
            colActions.setPrefWidth(150);
            colActions.setCellFactory(col -> new TableCell<>() {
                private final Button btnEdit = new Button("✏ Изменить");
                private final Button btnDel  = new Button("🗑 Удалить");

                {
                    btnEdit.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnDel.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnEdit.setOnAction(e -> {
                        Supplier s = getTableRow().getItem();
                        if (s != null) showDialog(s);
                    });
                    btnDel.setOnAction(e -> {
                        Supplier s = getTableRow().getItem();
                        if (s != null) handleDelete(s);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        setGraphic(new HBox(5, btnEdit, btnDel));
                    }
                }
            });
            tv.getColumns().add(colActions);
        }

        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_SUPPLIERS);
        if (r != null && r.isOk() && r.getData() instanceof List) {
            ObservableList<Supplier> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData())
                if (o instanceof Supplier) list.add((Supplier) o);
            table.setItems(list);
            lblStatus.setText("Поставщиков: " + list.size());
        } else {
            lblStatus.setText("Ошибка загрузки");
            if (r != null) showError(r.getMessage());
        }
    }

    private void handleDelete(Supplier s) {
        if (showConfirmation("Удалить поставщика «" + s.getName() + "»?")) {
            Response r = serverConnection.sendCommand(Command.DELETE_SUPPLIER, s.getId());
            if (r != null && r.isOk()) {
                showInfo("Поставщик удалён");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        }
    }

    private void showDialog(Supplier supplier) {
        Dialog<Supplier> dialog = new Dialog<>();
        dialog.setTitle(supplier == null ? "Новый поставщик" : "Редактировать поставщика");
        dialog.setHeaderText(supplier == null ? "Заполните данные поставщика" : "Измените данные поставщика");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName    = new TextField(supplier != null ? supplier.getName()    : "");
        TextField tfPhone   = new TextField(supplier != null ? supplier.getPhone()   : "");
        TextField tfEmail   = new TextField(supplier != null ? supplier.getEmail()   : "");
        TextField tfAddress = new TextField(supplier != null ? supplier.getAddress() : "");

        tfName.setPrefWidth(250);
        tfPhone.setPrefWidth(250);
        tfEmail.setPrefWidth(250);
        tfAddress.setPrefWidth(250);

        grid.addRow(0, new Label("Название:"), tfName);
        grid.addRow(1, new Label("Телефон:"),  tfPhone);
        grid.addRow(2, new Label("Email:"),    tfEmail);
        grid.addRow(3, new Label("Адрес:"),    tfAddress);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                Supplier s = supplier != null ? supplier : new Supplier();
                s.setName(tfName.getText().trim());
                s.setPhone(tfPhone.getText().trim());
                s.setEmail(tfEmail.getText().trim());
                s.setAddress(tfAddress.getText().trim());
                return s;
            }
            return null;
        });

        Optional<Supplier> result = dialog.showAndWait();
        result.ifPresent(s -> {
            Command cmd = supplier == null ? Command.ADD_SUPPLIER : Command.UPDATE_SUPPLIER;
            Response r  = serverConnection.sendCommand(cmd, s);
            if (r != null && r.isOk()) {
                showInfo(supplier == null ? "Поставщик добавлен" : "Поставщик обновлён");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    @Override
    public Parent getView() { return root; }
}