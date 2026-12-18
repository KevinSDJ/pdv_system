package com.restaurant.ui;

import com.restaurant.dao.SupplierDao;
import com.restaurant.model.Supplier;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class SupplierView {

    private final VBox root = new VBox(10);
    private final SupplierDao dao = new SupplierDao();
    private final TableView<Supplier> table = new TableView<>();
    private Supplier selected;

    private final TextField nameField = new TextField();
    private final TextField contactField = new TextField();
    private final TextField phoneField = new TextField();
    private final TextField emailField = new TextField();
    private final TextArea notesField = new TextArea();
    private final CheckBox activeBox = new CheckBox("Activo");

    public SupplierView() {
        root.setPadding(new Insets(16));
        Label title = new Label("Proveedores");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        TableColumn<Supplier, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setPrefWidth(180);
        TableColumn<Supplier, String> phoneCol = new TableColumn<>("Teléfono");
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        TableColumn<Supplier, String> emailCol = new TableColumn<>("Email");
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        table.getColumns().addAll(nameCol, phoneCol, emailCol);
        table.setPrefHeight(220);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selected = n;
            if (n != null) {
                nameField.setText(n.getName());
                contactField.setText(n.getContact());
                phoneField.setText(n.getPhone());
                emailField.setText(n.getEmail());
                notesField.setText(n.getNotes());
                activeBox.setSelected(n.isActive());
            }
        });

        notesField.setPrefRowCount(3);
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nombre"), nameField);
        form.addRow(1, new Label("Contacto"), contactField);
        form.addRow(2, new Label("Teléfono"), phoneField);
        form.addRow(3, new Label("Email"), emailField);
        form.addRow(4, new Label("Notas"), notesField);
        form.add(activeBox, 1, 5);
        activeBox.setSelected(true);

        Button save = new Button("Guardar");
        Button neu = new Button("Nuevo");
        Button refresh = new Button("Actualizar");
        save.setOnAction(e -> save());
        neu.setOnAction(e -> clear());
        refresh.setOnAction(e -> reload());

        root.getChildren().addAll(title, table, form, new HBox(8, save, neu, refresh));
        reload();
    }

    private void reload() {
        try {
            table.setItems(FXCollections.observableArrayList(dao.findAll()));
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    private void clear() {
        selected = null;
        table.getSelectionModel().clearSelection();
        nameField.clear();
        contactField.clear();
        phoneField.clear();
        emailField.clear();
        notesField.clear();
        activeBox.setSelected(true);
    }

    private void save() {
        try {
            Supplier s = selected != null ? selected : new Supplier();
            s.setName(nameField.getText().trim());
            s.setContact(contactField.getText().trim());
            s.setPhone(phoneField.getText().trim());
            s.setEmail(emailField.getText().trim());
            s.setNotes(notesField.getText());
            s.setActive(activeBox.isSelected());
            if (s.getName().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Nombre obligatorio").showAndWait();
                return;
            }
            if (s.getId() == null) dao.insert(s);
            else dao.update(s);
            reload();
            clear();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    public VBox getRoot() {
        return root;
    }
}
