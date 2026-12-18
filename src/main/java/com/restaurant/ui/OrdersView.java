package com.restaurant.ui;

import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.service.OrderService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

public class OrdersView {

    private final VBox root = new VBox(10);
    private final OrderService orderService = new OrderService();
    private final TableView<Order> table = new TableView<>();
    private final ListView<String> detailList = new ListView<>();

    public OrdersView() {
        root.setPadding(new Insets(16));

        Label title = new Label("Pedidos recientes");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        setupTable();
        table.setPrefHeight(280);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> showDetail(n));

        detailList.setPrefHeight(160);

        Button refresh = new Button("Actualizar");
        Button reprint = new Button("Reimprimir seleccionado");
        refresh.setOnAction(e -> reload());
        reprint.setOnAction(e -> reprint());

        HBox actions = new HBox(8, refresh, reprint);
        root.getChildren().addAll(title, table, new Label("Detalle del pedido"), detailList, actions);
        reload();
    }

    private void setupTable() {
        TableColumn<Order, String> numCol = new TableColumn<>("Número");
        numCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOrderNumber()));
        numCol.setPrefWidth(160);

        TableColumn<Order, String> tableCol = new TableColumn<>("Mesa");
        tableCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTableNumber() != null ? c.getValue().getTableNumber() : "-"));

        TableColumn<Order, String> sourceCol = new TableColumn<>("Origen");
        sourceCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSource()));

        TableColumn<Order, String> statusCol = new TableColumn<>("Estado");
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));

        TableColumn<Order, Object> totalCol = new TableColumn<>("Total");
        totalCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTotal()));

        TableColumn<Order, String> dateCol = new TableColumn<>("Fecha");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM HH:mm");
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreatedAt() != null ? fmt.format(c.getValue().getCreatedAt()) : ""));
        dateCol.setPrefWidth(110);

        table.getColumns().addAll(numCol, tableCol, sourceCol, statusCol, totalCol, dateCol);
    }

    private void reload() {
        try {
            table.setItems(FXCollections.observableArrayList(orderService.recent(50)));
        } catch (Exception e) {
            alert("Error", e.getMessage());
        }
    }

    private void showDetail(Order order) {
        detailList.getItems().clear();
        if (order == null) return;
        for (OrderItem item : order.getItems()) {
            String name = item.getProduct() != null ? item.getProduct().getName() : ("#" + item.getProductId());
            String line = item.getQuantity() + " x " + name + "  R$ " + item.getUnitPrice();
            if (item.getNotes() != null && !item.getNotes().isBlank()) {
                line += " (" + item.getNotes() + ")";
            }
            detailList.getItems().add(line);
        }
    }

    private void reprint() {
        Order o = table.getSelectionModel().getSelectedItem();
        if (o == null) {
            alert("Selección", "Selecciona un pedido");
            return;
        }
        try {
            orderService.reprint(o.getId());
            alert("OK", "Reimpresión enviada: " + o.getOrderNumber());
            reload();
        } catch (Exception e) {
            alert("Error de impresión", e.getMessage());
        }
    }

    private void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    public VBox getRoot() {
        return root;
    }
}
