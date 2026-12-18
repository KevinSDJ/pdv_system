package com.restaurant.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final Label statusLabel = new Label("Listo");

    public MainView() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab dashboardTab = new Tab("Dashboard", new DashboardView().getRoot());
        Tab productsTab = new Tab("Productos", new ProductView().getRoot());
        Tab printersTab = new Tab("Impresoras", new PrinterConfigView().getRoot());
        Tab ordersTab = new Tab("Pedidos", new OrdersView().getRoot());
        Tab suppliersTab = new Tab("Proveedores", new SupplierView().getRoot());
        Tab creditorsTab = new Tab("Acreedores", new CreditorView().getRoot());
        Tab financeTab = new Tab("Open Finance", new OpenFinanceView().getRoot());

        tabs.getTabs().addAll(dashboardTab, productsTab, printersTab, ordersTab,
                suppliersTab, creditorsTab, financeTab);

        ToolBar toolbar = new ToolBar();
        Label title = new Label("Restaurant POS");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        toolbar.getItems().addAll(title, new Separator(), statusLabel);

        root.setTop(toolbar);
        root.setCenter(tabs);
        root.setPadding(new Insets(0));
    }

    public BorderPane getRoot() {
        return root;
    }

    public void setStatus(String text) {
        statusLabel.setText(text);
    }
}
