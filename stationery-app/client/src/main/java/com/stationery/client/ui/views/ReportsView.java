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

import java.time.LocalDate;
import java.util.List;           // ← ЭТО БЫЛО НУЖНО ДОБАВИТЬ

public class ReportsView extends BaseView {
    private VBox root;
    private TableView<Object[]> salesTable;
    private DatePicker dpFrom, dpTo;
    private Label lblStatus;

    public ReportsView(ServerConnection serverConnection, User currentUser) {
        super(serverConnection, currentUser);
        initializeUI();
    }

    private void initializeUI() {
        root = new VBox(15);
        root.setPadding(new Insets(15));

        Label title = new Label("Отчёты");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        // Панель выбора периода
        HBox periodPanel = new HBox(10);
        periodPanel.setPadding(new Insets(10));
        periodPanel.setStyle("-fx-border-color: #ecf0f1; -fx-border-radius: 3;");

        dpFrom = new DatePicker(LocalDate.now().minusDays(30));
        dpTo = new DatePicker(LocalDate.now());

        Button btnSalesReport = new Button("Отчёт по продажам");
        btnSalesReport.setOnAction(e -> loadSalesReport());

        periodPanel.getChildren().addAll(
                new Label("С:"), dpFrom,
                new Label("По:"), dpTo,
                btnSalesReport
        );

        salesTable = createSalesTable();
        lblStatus = new Label("Выберите период и нажмите кнопку");

        root.getChildren().addAll(title, periodPanel, salesTable, lblStatus);
        VBox.setVgrow(salesTable, Priority.ALWAYS);
    }

    private TableView<Object[]> createSalesTable() {
        TableView<Object[]> tv = new TableView<>();

        TableColumn<Object[], String> colName = new TableColumn<>("Товар");
        colName.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>((String) c.getValue()[0]));

        TableColumn<Object[], Integer> colQty = new TableColumn<>("Продано");
        colQty.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>((Integer) c.getValue()[1]));

        TableColumn<Object[], String> colRevenue = new TableColumn<>("Выручка");
        colRevenue.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(
                String.format("%.2f руб.", c.getValue()[2])));

        tv.getColumns().addAll(colName, colQty, colRevenue);
        return tv;
    }

    private void loadSalesReport() {
        if (dpFrom.getValue() == null || dpTo.getValue() == null) {
            showError("Выберите период");
            return;
        }

        java.util.Map<String, String> params = new java.util.HashMap<>();
        params.put("from", dpFrom.getValue().toString());
        params.put("to", dpTo.getValue().toString());

        Response r = serverConnection.sendCommand(Command.GET_SALES_REPORT, params);
        if (r.isOk() && r.getData() instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object[]> dataList = (List<Object[]>) r.getData();
            ObservableList<Object[]> data = FXCollections.observableArrayList(dataList);
            salesTable.setItems(data);
            lblStatus.setText("Отчёт загружен (" + data.size() + " позиций)");
        } else {
            showError(r.getMessage() != null ? r.getMessage() : "Ошибка загрузки отчёта");
        }
    }

    @Override public Parent getView() { return root; }
    @Override public void refresh() { /* не используется */ }
}