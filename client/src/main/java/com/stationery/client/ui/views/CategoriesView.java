package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Category;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;
import java.util.Optional;

public class CategoriesView extends BaseView {
    private VBox root;
    private TableView<Category> tableCategories;
    private Label lblStatus;

    public CategoriesView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление категориями");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox controlPanel = createControlPanel();
        tableCategories = createCategoriesTable();

        lblStatus = new Label("Загрузка...");
        lblStatus.setStyle("-fx-text-fill: #7f8c8d;");

        root.getChildren().addAll(title, controlPanel, tableCategories, lblStatus);
        VBox.setVgrow(tableCategories, Priority.ALWAYS);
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
            btnAdd.setOnAction(e -> handleAddCategory());
            panel.getChildren().add(btnAdd);
        }

        return panel;
    }

    private TableView<Category> createCategoriesTable() {
        TableView<Category> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Category, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));
        colId.setPrefWidth(50);

        TableColumn<Category, String> colName = new TableColumn<>("Название");
        colName.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(300);

        TableColumn<Category, String> colInfo = new TableColumn<>("Описание");
        colInfo.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getInfo()));
        colInfo.setPrefWidth(350);

        table.getColumns().addAll(colId, colName, colInfo);

        // Колонка действий — только для ADMIN
        if (currentUser.getRole() == User.Role.ADMIN) {
            TableColumn<Category, Void> colActions = new TableColumn<>("Действия");
            colActions.setPrefWidth(150);
            colActions.setCellFactory(col -> new TableCell<>() {
                private final Button btnEdit   = new Button("✏ Изменить");
                private final Button btnDelete = new Button("🗑 Удалить");

                {
                    btnEdit.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnDelete.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-padding: 4px 8px;");
                    btnEdit.setOnAction(e -> {
                        Category c = getTableRow().getItem();
                        if (c != null) handleEditCategory(c);
                    });
                    btnDelete.setOnAction(e -> {
                        Category c = getTableRow().getItem();
                        if (c != null) handleDeleteCategory(c);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || getTableRow().getItem() == null) {
                        setGraphic(null);
                    } else {
                        setGraphic(new HBox(5, btnEdit, btnDelete));
                    }
                }
            });
            table.getColumns().add(colActions);
        }

        return table;
    }

    @Override
    public void refresh() {
        Response response = serverConnection.sendCommand(Command.GET_ALL_CATEGORIES);
        if (response != null && response.isOk() && response.getData() instanceof List) {
            ObservableList<Category> categories = FXCollections.observableArrayList();
            for (Object item : (List<?>) response.getData())
                if (item instanceof Category) categories.add((Category) item);
            tableCategories.setItems(categories);
            lblStatus.setText("Загружено категорий: " + categories.size());
        } else {
            lblStatus.setText("Ошибка загрузки");
            if (response != null) showError(response.getMessage());
        }
    }

    private void handleAddCategory() {
        Dialog<Category> dialog = new Dialog<>();
        dialog.setTitle("Добавить категорию");
        dialog.setHeaderText("Введите данные новой категории");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName = new TextField();
        tfName.setPromptText("Название категории");
        tfName.setPrefWidth(250);

        TextField tfInfo = new TextField();
        tfInfo.setPromptText("Описание (необязательно)");
        tfInfo.setPrefWidth(250);

        grid.addRow(0, new Label("Название:"), tfName);
        grid.addRow(1, new Label("Описание:"), tfInfo);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && !tfName.getText().trim().isEmpty()) {
                Category c = new Category();
                c.setName(tfName.getText().trim());
                c.setInfo(tfInfo.getText().trim());
                return c;
            }
            return null;
        });

        Optional<Category> result = dialog.showAndWait();
        result.ifPresent(category -> {
            Response r = serverConnection.sendCommand(Command.ADD_CATEGORY, category);
            if (r != null && r.isOk()) {
                showInfo("Категория добавлена");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    private void handleEditCategory(Category category) {
        Dialog<Category> dialog = new Dialog<>();
        dialog.setTitle("Редактировать категорию");
        dialog.setHeaderText("Измените данные категории");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName = new TextField(category.getName());
        tfName.setPrefWidth(250);

        TextField tfInfo = new TextField(category.getInfo() != null ? category.getInfo() : "");
        tfInfo.setPrefWidth(250);

        grid.addRow(0, new Label("Название:"), tfName);
        grid.addRow(1, new Label("Описание:"), tfInfo);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && !tfName.getText().trim().isEmpty()) {
                category.setName(tfName.getText().trim());
                category.setInfo(tfInfo.getText().trim());
                return category;
            }
            return null;
        });

        Optional<Category> result = dialog.showAndWait();
        result.ifPresent(c -> {
            Response r = serverConnection.sendCommand(Command.UPDATE_CATEGORY, c);
            if (r != null && r.isOk()) {
                showInfo("Категория обновлена");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        });
    }

    private void handleDeleteCategory(Category category) {
        if (showConfirmation("Удалить категорию «" + category.getName() + "»?\nВсе товары этой категории потеряют привязку.")) {
            Response r = serverConnection.sendCommand(Command.DELETE_CATEGORY, category.getId());
            if (r != null && r.isOk()) {
                showInfo("Категория удалена");
                refresh();
            } else {
                showError(r != null ? r.getMessage() : "Ошибка соединения");
            }
        }
    }

    @Override
    public Parent getView() {
        return root;
    }
}