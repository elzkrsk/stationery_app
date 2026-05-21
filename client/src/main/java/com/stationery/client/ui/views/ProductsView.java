package com.stationery.client.ui.views;

import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.stationery.client.network.ServerConnection;
import com.stationery.model.Product;
import com.stationery.model.Category;
import com.stationery.model.Supplier;
import com.stationery.model.User;
import com.stationery.protocol.Command;
import com.stationery.protocol.Response;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class ProductsView extends BaseView {
    private VBox root;
    private TableView<Product> tableProducts;
    private TextField txtSearch;
    private Label lblStatus;

    public ProductsView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
        refresh();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Управление товарами");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        HBox controlPanel = createControlPanel();
        tableProducts = createProductsTable();

        lblStatus = new Label("Загрузка...");

        root.getChildren().addAll(title, controlPanel, tableProducts, lblStatus);
        VBox.setVgrow(tableProducts, javafx.scene.layout.Priority.ALWAYS);
    }

    private HBox createControlPanel() {
        HBox panel = new HBox(10);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        txtSearch = new TextField();
        txtSearch.setPromptText("Поиск по названию...");
        txtSearch.setPrefWidth(250);

        Button btnSearch = new Button("Найти");
        Button btnRefresh = new Button("Обновить");
        Button btnAdd = new Button("+ Добавить товар");

        btnSearch.setOnAction(e -> handleSearch());
        btnRefresh.setOnAction(e -> refresh());
        btnAdd.setOnAction(e -> handleAddProduct());

        panel.getChildren().addAll(txtSearch, btnSearch, btnRefresh, btnAdd);
        return panel;
    }

    private TableView<Product> createProductsTable() {
        TableView<Product> table = new TableView<>();

        TableColumn<Product, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getId()));

        TableColumn<Product, String> colName = new TableColumn<>("Название");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getName()));
        colName.setPrefWidth(200);

        TableColumn<Product, String> colCategory = new TableColumn<>("Категория");
        colCategory.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getCategoryName()));

        TableColumn<Product, String> colSupplier = new TableColumn<>("Поставщик");
        colSupplier.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getSupplierName()));

        TableColumn<Product, BigDecimal> colPrice = new TableColumn<>("Цена");
        colPrice.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getPrice()));

        TableColumn<Product, Integer> colStock = new TableColumn<>("Остаток");
        colStock.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getStock()));

        TableColumn<Product, Void> colActions = new TableColumn<>("Действия");
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("✏");
            private final Button del = new Button("🗑");

            {
                del.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                edit.setOnAction(e -> handleEditProduct(getTableRow().getItem()));
                del.setOnAction(e -> handleDeleteProduct(getTableRow().getItem()));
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

        table.getColumns().addAll(colId, colName, colCategory, colSupplier, colPrice, colStock, colActions);
        return table;
    }

    @Override
    public void refresh() {
        Response response = serverConnection.sendCommand(Command.GET_ALL_PRODUCTS);
        if (response.isOk() && response.getData() instanceof List) {
            ObservableList<Product> products = FXCollections.observableArrayList();
            for (Object item : (List<?>) response.getData()) {
                if (item instanceof Product) products.add((Product) item);
            }
            tableProducts.setItems(products);
            lblStatus.setText("Товаров: " + products.size());
        } else {
            showError(response.getMessage());
            lblStatus.setText("Ошибка загрузки");
        }
    }

    private void handleSearch() {
        String query = txtSearch.getText().trim();
        if (query.isEmpty()) {
            refresh();
            return;
        }

        Response response = serverConnection.sendCommand(Command.SEARCH_PRODUCTS, query);
        if (response.isOk() && response.getData() instanceof List) {
            ObservableList<Product> products = FXCollections.observableArrayList();
            for (Object item : (List<?>) response.getData()) {
                if (item instanceof Product) products.add((Product) item);
            }
            tableProducts.setItems(products);
            lblStatus.setText("Найдено: " + products.size());
        } else {
            showError(response.getMessage());
        }
    }

    private void handleAddProduct() {
        if (!hasPermission()) return;
        showProductDialog(null);
    }

    private void handleEditProduct(Product product) {
        if (!hasPermission() || product == null) return;
        showProductDialog(product);
    }

    private void handleDeleteProduct(Product product) {
        if (!hasPermission() || product == null) return;
        if (showConfirmation("Удалить товар: " + product.getName() + "?")) {
            Response response = serverConnection.sendCommand(Command.DELETE_PRODUCT, product.getId());
            if (response.isOk()) {
                showInfo("Товар удалён");
                refresh();
            } else {
                showError(response.getMessage());
            }
        }
    }

    private void showProductDialog(Product existing) {
        Dialog<Product> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Новый товар" : "Редактировать товар");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField tfName = new TextField(existing != null ? existing.getName() : "");
        TextField tfPrice = new TextField(existing != null ? existing.getPrice().toString() : "");
        TextField tfStock = new TextField(existing != null ? String.valueOf(existing.getStock()) : "");

        ComboBox<Category> cbCategory = createCategoryCombo();
        ComboBox<Supplier> cbSupplier = createSupplierCombo();

        if (existing != null) {
            cbCategory.getItems().stream()
                    .filter(c -> c.getId() == existing.getCategoryId())
                    .findFirst().ifPresent(cbCategory::setValue);
            cbSupplier.getItems().stream()
                    .filter(s -> s.getId() == existing.getSupplierId())
                    .findFirst().ifPresent(cbSupplier::setValue);
        }

        grid.addRow(0, new Label("Название:"), tfName);
        grid.addRow(1, new Label("Категория:"), cbCategory);
        grid.addRow(2, new Label("Поставщик:"), cbSupplier);
        grid.addRow(3, new Label("Цена (руб.):"), tfPrice);
        grid.addRow(4, new Label("Остаток:"), tfStock);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                try {
                    Product p = existing != null ? existing : new Product();
                    p.setName(tfName.getText().trim());
                    p.setPrice(new BigDecimal(tfPrice.getText().trim()));
                    p.setStock(Integer.parseInt(tfStock.getText().trim()));
                    p.setCategoryId(cbCategory.getValue() != null ? cbCategory.getValue().getId() : 0);
                    p.setSupplierId(cbSupplier.getValue() != null ? cbSupplier.getValue().getId() : 0);
                    return p;
                } catch (Exception e) {
                    showError("Некорректные данные");
                    return null;
                }
            }
            return null;
        });

        Optional<Product> result = dialog.showAndWait();
        result.ifPresent(product -> {
            Response r = serverConnection.sendCommand(
                    existing == null ? Command.ADD_PRODUCT : Command.UPDATE_PRODUCT,
                    product);
            if (r.isOk()) {
                showInfo("Товар успешно сохранён");
                refresh();
            } else {
                showError(r.getMessage());
            }
        });
    }

    private ComboBox<Category> createCategoryCombo() {
        ComboBox<Category> cb = new ComboBox<>();
        Response r = serverConnection.sendCommand(Command.GET_ALL_CATEGORIES);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Category> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Category) list.add((Category) o);
            }
            cb.setItems(list);
        }
        return cb;
    }

    private ComboBox<Supplier> createSupplierCombo() {
        ComboBox<Supplier> cb = new ComboBox<>();
        Response r = serverConnection.sendCommand(Command.GET_ALL_SUPPLIERS);
        if (r.isOk() && r.getData() instanceof List) {
            ObservableList<Supplier> list = FXCollections.observableArrayList();
            for (Object o : (List<?>) r.getData()) {
                if (o instanceof Supplier) list.add((Supplier) o);
            }
            cb.setItems(list);
        }
        return cb;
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