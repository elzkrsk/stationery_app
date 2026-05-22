package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;

public class UsersView extends BaseView {
    private VBox root;
    private TableView<User> table;
    private Label lblStatus;

    public UsersView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление пользователями");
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
        btnAdd.setDisable(currentUser.getRole() != User.Role.ADMIN);

        panel.getChildren().addAll(btnRefresh, btnAdd);
        return panel;
    }

    private TableView<User> createTable() {
        TableView<User> tv = new TableView<>();

        TableColumn<User, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<User, String> colUsername = new TableColumn<>("Логин");
        colUsername.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getUsername()));

        TableColumn<User, String> colName = new TableColumn<>("ФИО");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getFullName()));
        colName.setPrefWidth(200);

        TableColumn<User, String> colRole = new TableColumn<>("Роль");
        colRole.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getRole().name()));

        TableColumn<User, Boolean> colActive = new TableColumn<>("Активен");
        colActive.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().isActive()));

        TableColumn<User, Void> colActions = new TableColumn<>("Действия");
        colActions.setPrefWidth(140);
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Редактировать");
            private final Button del = new Button("Удалить");

            {
                edit.setOnAction(e -> handleEdit(getTableRow().getItem()));
                del.setOnAction(e -> handleDelete(getTableRow().getItem()));
                del.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(new HBox(8, edit, del));
                }
            }
        });

        tv.getColumns().addAll(colId, colUsername, colName, colRole, colActive, colActions);
        return tv;
    }

    @Override
    public void refresh() {
        Response r = serverConnection.sendCommand(Command.GET_ALL_USERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<User> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof User) list.add((User) o);
            }
            table.setItems(list);
            lblStatus.setText("Пользователей: " + list.size());
        } else {
            showError(r.getMessage());
        }
    }

    private void handleAdd() {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Новый пользователь");
        dialog.setHeaderText("Заполните данные нового пользователя");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField     tfUsername = new TextField();
        tfUsername.setPromptText("Логин");
        tfUsername.setPrefWidth(250);

        PasswordField tfPassword = new PasswordField();
        tfPassword.setPromptText("Пароль (мин. 3 символа)");
        tfPassword.setPrefWidth(250);

        TextField     tfFullName = new TextField();
        tfFullName.setPromptText("Полное имя");
        tfFullName.setPrefWidth(250);

        ComboBox<User.Role> cbRole = new ComboBox<>();
        cbRole.getItems().addAll(User.Role.values());
        cbRole.setValue(User.Role.EMPLOYEE);
        cbRole.setPrefWidth(250);

        CheckBox cbActive = new CheckBox("Активен");
        cbActive.setSelected(true);

        grid.addRow(0, new Label("Логин:"),  tfUsername);
        grid.addRow(1, new Label("Пароль:"), tfPassword);
        grid.addRow(2, new Label("ФИО:"),    tfFullName);
        grid.addRow(3, new Label("Роль:"),   cbRole);
        grid.addRow(4, new Label(""),        cbActive);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // Кнопка OK неактивна пока поля пустые
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        tfUsername.textProperty().addListener((obs, o, n) ->
                okBtn.setDisable(n.trim().isEmpty() || tfPassword.getText().isEmpty() || tfFullName.getText().trim().isEmpty()));
        tfPassword.textProperty().addListener((obs, o, n) ->
                okBtn.setDisable(tfUsername.getText().trim().isEmpty() || n.isEmpty() || tfFullName.getText().trim().isEmpty()));
        tfFullName.textProperty().addListener((obs, o, n) ->
                okBtn.setDisable(tfUsername.getText().trim().isEmpty() || tfPassword.getText().isEmpty() || n.trim().isEmpty()));

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                if (tfPassword.getText().length() < 3) {
                    showError("Пароль должен содержать минимум 3 символа");
                    return null;
                }
                // Передаём пароль plain text — сервер хеширует в handleAddUser
                User u = new User(
                        tfUsername.getText().trim(),
                        tfPassword.getText(),
                        tfFullName.getText().trim(),
                        cbRole.getValue()
                );
                u.setActive(cbActive.isSelected());
                return u;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(user -> {
            Response r = serverConnection.sendCommand(Command.ADD_USER, user);
            if (r != null && r.isOk()) {
                showInfo("Пользователь «" + user.getUsername() + "» добавлен");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    private void handleEdit(User user) {
        if (user == null || currentUser.getRole() != User.Role.ADMIN) {
            showError("Недостаточно прав");
            return;
        }

        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Редактирование пользователя");
        dialog.setHeaderText("Пользователь: " + user.getUsername());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfFullName = new TextField(user.getFullName());
        ComboBox<User.Role> cbRole = new ComboBox<>();
        cbRole.getItems().addAll(User.Role.values());
        cbRole.setValue(user.getRole());

        CheckBox cbActive = new CheckBox("Активен");
        cbActive.setSelected(user.isActive());

        grid.addRow(0, new Label("ФИО:"), tfFullName);
        grid.addRow(1, new Label("Роль:"), cbRole);
        grid.addRow(2, new Label(""), cbActive);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                user.setFullName(tfFullName.getText().trim());
                user.setRole(cbRole.getValue());
                user.setActive(cbActive.isSelected());
                return user;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedUser -> {
            Response response = serverConnection.sendCommand(Command.UPDATE_USER, updatedUser);
            if (response.isOk()) {
                showInfo("Пользователь успешно обновлён");
                refresh();
            } else {
                showError(response.getMessage());
            }
        });
    }

    private void handleDelete(User user) {
        if (user == null) return;
        if (currentUser.getRole() != User.Role.ADMIN) {
            showError("Только администратор может удалять пользователей");
            return;
        }
        if (user.getUsername().equals("admin")) {
            showError("Нельзя удалить главного администратора!");
            return;
        }

        if (showConfirmation("Вы действительно хотите удалить пользователя\n" + user.getFullName() + " (" + user.getUsername() + ")?")) {
            Response r = serverConnection.sendCommand(Command.DELETE_USER, user.getId());
            if (r.isOk()) {
                showInfo("Пользователь удалён");
                refresh();
            } else {
                showError(r.getMessage());
            }
        }
    }

    @Override
    public Parent getView() {
        return root;
    }
}