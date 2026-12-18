package com.restaurant.ui;

import com.restaurant.dao.ProductDao;
import com.restaurant.model.Product;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;

public class ProductView {

    private final VBox root = new VBox(10);
    private final ProductDao dao = new ProductDao();
    private final TableView<Product> table = new TableView<>();
    private Product selected;

    private final TextField nameField = new TextField();
    private final TextField categoryField = new TextField();
    private final TextField priceField = new TextField();
    private final TextField costField = new TextField();
    private final TextField stockField = new TextField();
    private final TextField minStockField = new TextField();
    private final ComboBox<String> targetBox = new ComboBox<>(
            FXCollections.observableArrayList("KITCHEN", "BAR", "CASHIER"));
    private final CheckBox activeBox = new CheckBox("Activo");

    public ProductView() {
        root.setPadding(new Insets(16));

        Label title = new Label("Productos / Items");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        setupTable();
        table.setPrefHeight(320);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selected = n;
            if (n != null) fillForm(n);
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nombre"), nameField);
        form.addRow(1, new Label("Categoría"), categoryField);
        form.addRow(2, new Label("Precio"), priceField);
        form.addRow(3, new Label("Costo"), costField);
        form.addRow(4, new Label("Stock"), stockField);
        form.addRow(5, new Label("Stock mín."), minStockField);
        form.addRow(6, new Label("Imprime en"), targetBox);
        form.add(activeBox, 1, 7);
        nameField.setPrefWidth(260);
        targetBox.getSelectionModel().select("KITCHEN");
        activeBox.setSelected(true);

        Button saveBtn = new Button("Guardar");
        Button newBtn = new Button("Nuevo");
        Button refreshBtn = new Button("Actualizar lista");
        saveBtn.setOnAction(e -> save());
        newBtn.setOnAction(e -> clearForm());
        refreshBtn.setOnAction(e -> reload());

        HBox actions = new HBox(8, saveBtn, newBtn, refreshBtn);
        root.getChildren().addAll(title, table, form, actions);
        reload();
    }

    private void setupTable() {
        TableColumn<Product, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setPrefWidth(180);

        TableColumn<Product, String> catCol = new TableColumn<>("Categoría");
        catCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));

        TableColumn<Product, BigDecimal> priceCol = new TableColumn<>("Precio");
        priceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrice()));

        TableColumn<Product, Integer> stockCol = new TableColumn<>("Stock");
        stockCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStock()));

        TableColumn<Product, String> targetCol = new TableColumn<>("Impresora");
        targetCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPrintTarget()));

        TableColumn<Product, Boolean> activeCol = new TableColumn<>("Activo");
        activeCol.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().isActive()));

        table.getColumns().addAll(nameCol, catCol, priceCol, stockCol, targetCol, activeCol);
    }

    private void reload() {
        try {
            table.setItems(FXCollections.observableArrayList(dao.findAll(false)));
        } catch (Exception e) {
            alert("Error", e.getMessage());
        }
    }

    private void fillForm(Product p) {
        nameField.setText(p.getName());
        categoryField.setText(p.getCategory());
        priceField.setText(p.getPrice() != null ? p.getPrice().toPlainString() : "");
        costField.setText(p.getCost() != null ? p.getCost().toPlainString() : "");
        stockField.setText(String.valueOf(p.getStock()));
        minStockField.setText(String.valueOf(p.getMinStock()));
        targetBox.setValue(p.getPrintTarget());
        activeBox.setSelected(p.isActive());
    }

    private void clearForm() {
        selected = null;
        table.getSelectionModel().clearSelection();
        nameField.clear();
        categoryField.clear();
        priceField.clear();
        costField.clear();
        stockField.setText("0");
        minStockField.setText("0");
        targetBox.setValue("KITCHEN");
        activeBox.setSelected(true);
    }

    private void save() {
        try {
            Product p = selected != null ? selected : new Product();
            p.setName(nameField.getText().trim());
            p.setCategory(categoryField.getText().trim());
            p.setPrice(new BigDecimal(priceField.getText().trim().replace(",", ".")));
            p.setCost(costField.getText().isBlank() ? BigDecimal.ZERO
                    : new BigDecimal(costField.getText().trim().replace(",", ".")));
            p.setStock(Integer.parseInt(stockField.getText().trim()));
            p.setMinStock(Integer.parseInt(minStockField.getText().trim()));
            p.setPrintTarget(targetBox.getValue());
            p.setActive(activeBox.isSelected());

            if (p.getName().isBlank()) {
                alert("Validación", "El nombre es obligatorio");
                return;
            }

            if (p.getId() == null) {
                dao.insert(p);
            } else {
                dao.update(p);
            }
            reload();
            clearForm();
        } catch (Exception e) {
            alert("Error al guardar", e.getMessage());
        }
    }

    private void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    public VBox getRoot() {
        return root;
    }
}
