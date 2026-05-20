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

        root.getChildren().addAll(title, controls, table, lblStatus);
        VBox.setVgrow(table, Priority.ALWAYS);
    }

    private HBox createControlPanel() {
        HBox panel = new HBox(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        Button btnRefresh = new Button("Обновить");
        Button btnAdd = new Button("+ Добавить");

        btnRefresh.setOnAction(e -> refresh());
        btnAdd.setOnAction(e -> handleAdd());
        if (currentUser.getRole() == User.Role.GUEST) btnAdd.setDisable(true);

        panel.getChildren().addAll(btnRefresh, btnAdd);
        return panel;
    }

    private TableView<Supplier> createTable() {
        TableView<Supplier> tv = new TableView<>();

        TableColumn<Supplier, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<Supplier, String> colName = new TableColumn<>("Название");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(180);

        TableColumn<Supplier, String> colPhone = new TableColumn<>("Телефон");
        colPhone.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPhone()));

        TableColumn<Supplier, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getEmail()));

        TableColumn<Supplier, String> colAddress = new TableColumn<>("Адрес");
        colAddress.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getAddress()));
        colAddress.setPrefWidth(250);

        TableColumn<Supplier, Void> colActions = new TableColumn<>("Действия");
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Изм.");
            private final Button del = new Button("Удал.");
            {
                del.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                edit.setOnAction(e -> handleEdit(getTableRow().getItem()));
                del.setOnAction(e -> handleDelete(getTableRow().getItem()));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : new HBox(5, edit, del));
            }
        });

        tv.getColumns().addAll(colId, colName, colPhone, colEmail, colAddress, colActions);
        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_SUPPLIERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Supplier> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) if (o instanceof Supplier) list.add((Supplier) o);
            table.setItems(list);
            lblStatus.setText("Поставщиков: " + list.size());
        } else {
            showError(r.getMessage());
        }
    }

    private void handleAdd() { if (hasPermission()) showDialog(null); }
    private void handleEdit(Supplier s) { if (hasPermission() && s != null) showDialog(s); }

    private void handleDelete(Supplier s) {
        if (!hasPermission() || s == null) return;
        if (showConfirmation("Удалить поставщика " + s.getName() + "?")) {
            Response r = serverConnection.sendCommand(Command.DELETE_SUPPLIER, s.getId());
            if (r.isOk()) { showInfo("Удалено"); refresh(); }
            else showError(r.getMessage());
        }
    }

    private void showDialog(Supplier supplier) {
        Dialog<Supplier> dialog = new Dialog<>();
        dialog.setTitle(supplier == null ? "Новый поставщик" : "Редактировать поставщика");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10); grid.setPadding(new Insets(20));

        TextField tfName = new TextField(supplier != null ? supplier.getName() : "");
        TextField tfPhone = new TextField(supplier != null ? supplier.getPhone() : "");
        TextField tfEmail = new TextField(supplier != null ? supplier.getEmail() : "");
        TextField tfAddress = new TextField(supplier != null ? supplier.getAddress() : "");

        grid.addRow(0, new Label("Название:"), tfName);
        grid.addRow(1, new Label("Телефон:"), tfPhone);
        grid.addRow(2, new Label("Email:"), tfEmail);
        grid.addRow(3, new Label("Адрес:"), tfAddress);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> btn == ButtonType.OK ?
                createSupplierFromFields(tfName, tfPhone, tfEmail, tfAddress, supplier) : null);

        dialog.showAndWait().ifPresent(s -> {
            Response r = supplier == null ?
                    serverConnection.sendCommand(Command.ADD_SUPPLIER, s) :
                    serverConnection.sendCommand(Command.UPDATE_SUPPLIER, s);
            if (r.isOk()) { showInfo("Сохранено"); refresh(); }
            else showError(r.getMessage());
        });
    }

    private Supplier createSupplierFromFields(TextField n, TextField p, TextField e, TextField a, Supplier existing) {
        Supplier s = existing != null ? existing : new Supplier();
        s.setName(n.getText());
        s.setPhone(p.getText());
        s.setEmail(e.getText());
        s.setAddress(a.getText());
        return s;
    }

    private boolean hasPermission() {
        if (currentUser.getRole() == User.Role.GUEST) {
            showError("Недостаточно прав");
            return false;
        }
        return true;
    }

    @Override public Parent getView() { return root; }
}