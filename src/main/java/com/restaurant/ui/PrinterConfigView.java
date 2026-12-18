package com.restaurant.ui;

import com.restaurant.dao.PrinterDao;
import com.restaurant.model.Printer;
import com.restaurant.service.PrintService;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class PrinterConfigView {

    private final VBox root = new VBox(10);
    private final PrinterDao dao = new PrinterDao();
    private final PrintService printService = new PrintService();
    private final TableView<Printer> table = new TableView<>();
    private Printer selected;

    private final TextField nameField = new TextField();
    private final TextField ipField = new TextField();
    private final TextField portField = new TextField("9100");
    private final ComboBox<String> roleBox = new ComboBox<>(
            FXCollections.observableArrayList("KITCHEN", "BAR", "CASHIER"));
    private final CheckBox activeBox = new CheckBox("Activa");

    public PrinterConfigView() {
        root.setPadding(new Insets(16));

        Label title = new Label("Configuración de impresoras (ESC/POS por Ethernet)");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Label help = new Label("Asigna IP fija a cada impresora térmica. Puerto típico: 9100. Roles: KITCHEN, BAR, CASHIER.");
        help.setWrapText(true);

        setupTable();
        table.setPrefHeight(250);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selected = n;
            if (n != null) {
                nameField.setText(n.getName());
                ipField.setText(n.getIp());
                portField.setText(String.valueOf(n.getPort()));
                roleBox.setValue(n.getRole());
                activeBox.setSelected(n.isActive());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nombre"), nameField);
        form.addRow(1, new Label("IP"), ipField);
        form.addRow(2, new Label("Puerto"), portField);
        form.addRow(3, new Label("Rol"), roleBox);
        form.add(activeBox, 1, 4);
        nameField.setPrefWidth(220);
        roleBox.getSelectionModel().select("KITCHEN");
        activeBox.setSelected(true);

        Button saveBtn = new Button("Guardar");
        Button newBtn = new Button("Nueva");
        Button testBtn = new Button("Probar impresión");
        Button delBtn = new Button("Eliminar");
        Button refreshBtn = new Button("Actualizar");

        saveBtn.setOnAction(e -> save());
        newBtn.setOnAction(e -> clearForm());
        testBtn.setOnAction(e -> testPrint());
        delBtn.setOnAction(e -> delete());
        refreshBtn.setOnAction(e -> reload());

        HBox actions = new HBox(8, saveBtn, newBtn, testBtn, delBtn, refreshBtn);
        root.getChildren().addAll(title, help, table, form, actions);
        reload();
    }

    private void setupTable() {
        TableColumn<Printer, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setPrefWidth(150);

        TableColumn<Printer, String> ipCol = new TableColumn<>("IP");
        ipCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIp()));
        ipCol.setPrefWidth(130);

        TableColumn<Printer, Number> portCol = new TableColumn<>("Puerto");
        portCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getPort()));

        TableColumn<Printer, String> roleCol = new TableColumn<>("Rol");
        roleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole()));

        TableColumn<Printer, Boolean> activeCol = new TableColumn<>("Activa");
        activeCol.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().isActive()));

        table.getColumns().addAll(nameCol, ipCol, portCol, roleCol, activeCol);
    }

    private void reload() {
        try {
            table.setItems(FXCollections.observableArrayList(dao.findAll()));
        } catch (Exception e) {
            alert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    private void clearForm() {
        selected = null;
        table.getSelectionModel().clearSelection();
        nameField.clear();
        ipField.clear();
        portField.setText("9100");
        roleBox.setValue("KITCHEN");
        activeBox.setSelected(true);
    }

    private void save() {
        try {
            Printer p = selected != null ? selected : new Printer();
            p.setName(nameField.getText().trim());
            p.setIp(ipField.getText().trim());
            p.setPort(Integer.parseInt(portField.getText().trim()));
            p.setRole(roleBox.getValue());
            p.setActive(activeBox.isSelected());
            if (p.getName().isBlank() || p.getIp().isBlank()) {
                alert(Alert.AlertType.WARNING, "Validación", "Nombre e IP son obligatorios");
                return;
            }
            if (p.getId() == null) dao.insert(p);
            else dao.update(p);
            reload();
            clearForm();
        } catch (Exception e) {
            alert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    private void testPrint() {
        Printer p = selected;
        if (p == null) {
            // probar con datos del formulario
            p = new Printer();
            p.setName(nameField.getText());
            p.setIp(ipField.getText().trim());
            try {
                p.setPort(Integer.parseInt(portField.getText().trim()));
            } catch (NumberFormatException e) {
                alert(Alert.AlertType.WARNING, "Puerto", "Puerto inválido");
                return;
            }
            p.setRole(roleBox.getValue());
        }
        if (p.getIp() == null || p.getIp().isBlank()) {
            alert(Alert.AlertType.WARNING, "IP", "Indica la IP de la impresora");
            return;
        }
        try {
            printService.testPrint(p);
            alert(Alert.AlertType.INFORMATION, "Impresión", "Ticket de prueba enviado a " + p.getIp());
        } catch (Exception e) {
            alert(Alert.AlertType.ERROR, "Fallo de impresión", e.getMessage());
        }
    }

    private void delete() {
        if (selected == null) return;
        try {
            dao.delete(selected.getId());
            reload();
            clearForm();
        } catch (Exception e) {
            alert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    private void alert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.setHeaderText(title);
        a.showAndWait();
    }

    public VBox getRoot() {
        return root;
    }
}
