package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Category;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.util.List;

/**
 * Представление для управления категориями.
 */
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
        root = new VBox();
        root.setSpacing(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление категориями");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox controlPanel = createControlPanel();
        tableCategories = createCategoriesTable();

        lblStatus = new Label("Загрузка...");
        lblStatus.setStyle("-fx-text-fill: #7f8c8d;");

        root.getChildren().addAll(title, controlPanel, tableCategories, lblStatus);
        VBox.setVgrow(tableCategories, javafx.scene.layout.Priority.ALWAYS);
    }

    private HBox createControlPanel() {
        HBox panel = new HBox();
        panel.setSpacing(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        Button btnRefresh = new Button("Обновить");
        btnRefresh.setOnAction(e -> refresh());

        Button btnAdd = new Button("+ Добавить");
        btnAdd.setStyle("-fx-padding: 8px 15px;");
        btnAdd.setOnAction(e -> handleAddCategory());

        panel.getChildren().addAll(btnRefresh, btnAdd);
        return panel;
    }

    private TableView<Category> createCategoriesTable() {
        TableView<Category> table = new TableView<>();

        TableColumn<Category, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getId()));
        colId.setPrefWidth(50);

        TableColumn<Category, String> colName = new TableColumn<>("Название");
        colName.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getName()));
        colName.setPrefWidth(300);

        TableColumn<Category, String> colActions = new TableColumn<>("Действия");
        colActions.setCellValueFactory(cellData -> 
            new javafx.beans.property.SimpleObjectProperty<>("Изм. | Удал."));
        colActions.setPrefWidth(100);
        colActions.setCellFactory(col -> new TableCell<Category, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableView().getItems().isEmpty()) {
                    setGraphic(null);
                } else {
                    Category category = getTableView().getItems().get(getIndex());
                    HBox hbox = new HBox(5);
                    
                    Button btnEdit = new Button("Изм.");
                    btnEdit.setPrefWidth(50);
                    btnEdit.setOnAction(e -> handleEditCategory(category));
                    
                    Button btnDelete = new Button("Удал.");
                    btnDelete.setPrefWidth(50);
                    btnDelete.setStyle("-fx-text-fill: white; -fx-background-color: #e74c3c;");
                    btnDelete.setOnAction(e -> handleDeleteCategory(category));
                    
                    hbox.getChildren().addAll(btnEdit, btnDelete);
                    setGraphic(hbox);
                }
            }
        });

        table.getColumns().addAll(colId, colName, colActions);
        return table;
    }

    @Override
    public void refresh() {
        Response response = serverConnection.sendCommand(Command.GET_ALL_CATEGORIES);
        if (response.isOk() && response.getData() instanceof List) {
            List<?> items = (List<?>) response.getData();
            ObservableList<Category> categories = FXCollections.observableArrayList();
            for (Object item : items) {
                if (item instanceof Category) {
                    categories.add((Category) item);
                }
            }
            tableCategories.setItems(categories);
            lblStatus.setText("Загружено категорий: " + categories.size());
        } else {
            showError(response.getMessage());
            lblStatus.setText("Ошибка загрузки");
        }
    }

    private void handleAddCategory() {
        if (!hasPermission()) return;

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Добавить категорию");
        dialog.setHeaderText("Введите название категории");
        dialog.setContentText("Название:");

        dialog.showAndWait().ifPresent(name -> {
            if (!name.trim().isEmpty()) {
                Category category = new Category();
                category.setName(name);
                Response response = serverConnection.sendCommand(Command.ADD_CATEGORY, category);
                if (response.isOk()) {
                    showInfo("Категория добавлена");
                    refresh();
                } else {
                    showError(response.getMessage());
                }
            }
        });
    }

    private void handleEditCategory(Category category) {
        if (!hasPermission()) return;

        TextInputDialog dialog = new TextInputDialog(category.getName());
        dialog.setTitle("Редактировать категорию");
        dialog.setHeaderText("Введите новое название");
        dialog.setContentText("Название:");

        dialog.showAndWait().ifPresent(name -> {
            if (!name.trim().isEmpty()) {
                category.setName(name);
                Response response = serverConnection.sendCommand(Command.UPDATE_CATEGORY, category);
                if (response.isOk()) {
                    showInfo("Категория обновлена");
                    refresh();
                } else {
                    showError(response.getMessage());
                }
            }
        });
    }

    private void handleDeleteCategory(Category category) {
        if (!hasPermission()) return;

        if (showConfirmation("Удалить категорию: " + category.getName() + "?")) {
            Response response = serverConnection.sendCommand(Command.DELETE_CATEGORY, category.getId());
            if (response.isOk()) {
                showInfo("Категория удалена");
                refresh();
            } else {
                showError(response.getMessage());
            }
        }
    }

    private boolean hasPermission() {
        if (currentUser.getRole() == User.Role.GUEST) {
            showError("У вас нет прав для этого действия");
            return false;
        }
        return true;
    }

    @Override
    public Parent getView() {
        return root;
    }
}
