package com.restaurant.ui;

import com.restaurant.dao.CreditorDao;
import com.restaurant.model.Creditor;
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
import java.time.LocalDate;

public class CreditorView {

    private final VBox root = new VBox(10);
    private final CreditorDao dao = new CreditorDao();
    private final TableView<Creditor> table = new TableView<>();
    private Creditor selected;

    private final TextField nameField = new TextField();
    private final TextField amountField = new TextField();
    private final DatePicker duePicker = new DatePicker();
    private final CheckBox paidBox = new CheckBox("Pagado");
    private final TextArea notesField = new TextArea();

    public CreditorView() {
        root.setPadding(new Insets(16));
        Label title = new Label("Acreedores / Cuentas por pagar");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        TableColumn<Creditor, String> nameCol = new TableColumn<>("Nombre");
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        nameCol.setPrefWidth(160);
        TableColumn<Creditor, BigDecimal> amountCol = new TableColumn<>("Monto");
        amountCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getAmount()));
        TableColumn<Creditor, LocalDate> dueCol = new TableColumn<>("Vence");
        dueCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDueDate()));
        TableColumn<Creditor, Boolean> paidCol = new TableColumn<>("Pagado");
        paidCol.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().isPaid()));
        table.getColumns().addAll(nameCol, amountCol, dueCol, paidCol);
        table.setPrefHeight(220);
        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selected = n;
            if (n != null) {
                nameField.setText(n.getName());
                amountField.setText(n.getAmount() != null ? n.getAmount().toPlainString() : "");
                duePicker.setValue(n.getDueDate());
                paidBox.setSelected(n.isPaid());
                notesField.setText(n.getNotes());
            }
        });

        notesField.setPrefRowCount(3);
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Nombre"), nameField);
        form.addRow(1, new Label("Monto"), amountField);
        form.addRow(2, new Label("Vencimiento"), duePicker);
        form.add(paidBox, 1, 3);
        form.addRow(4, new Label("Notas"), notesField);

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
        amountField.clear();
        duePicker.setValue(null);
        paidBox.setSelected(false);
        notesField.clear();
    }

    private void save() {
        try {
            Creditor cr = selected != null ? selected : new Creditor();
            cr.setName(nameField.getText().trim());
            cr.setAmount(new BigDecimal(amountField.getText().trim().replace(",", ".")));
            cr.setDueDate(duePicker.getValue());
            cr.setPaid(paidBox.isSelected());
            cr.setNotes(notesField.getText());
            if (cr.getName().isBlank()) {
                new Alert(Alert.AlertType.WARNING, "Nombre obligatorio").showAndWait();
                return;
            }
            if (cr.getId() == null) dao.insert(cr);
            else dao.update(cr);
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
