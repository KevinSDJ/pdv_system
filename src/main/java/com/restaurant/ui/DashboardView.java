package com.restaurant.ui;

import com.restaurant.dao.DashboardDao;
import com.restaurant.dao.ProductDao;
import com.restaurant.model.Product;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public class DashboardView {

    private final VBox root = new VBox(12);
    private final DashboardDao dashboardDao = new DashboardDao();
    private final ProductDao productDao = new ProductDao();

    private final Label lblSalesToday = new Label("-");
    private final Label lblSalesMonth = new Label("-");
    private final Label lblOrdersToday = new Label("-");
    private final Label lblExpensesMonth = new Label("-");
    private final ListView<String> lowStockList = new ListView<>();
    private final BarChart<String, Number> salesChart;

    public DashboardView() {
        root.setPadding(new Insets(16));

        Label title = new Label("Dashboard");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        GridPane cards = new GridPane();
        cards.setHgap(16);
        cards.setVgap(8);
        cards.add(card("Ventas hoy", lblSalesToday), 0, 0);
        cards.add(card("Ventas mes", lblSalesMonth), 1, 0);
        cards.add(card("Pedidos hoy", lblOrdersToday), 2, 0);
        cards.add(card("Gastos mes", lblExpensesMonth), 3, 0);

        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();
        salesChart = new BarChart<>(xAxis, yAxis);
        salesChart.setTitle("Ventas últimos 7 días");
        salesChart.setPrefHeight(280);
        salesChart.setLegendVisible(false);

        Label lowTitle = new Label("Stock bajo mínimo");
        lowTitle.setStyle("-fx-font-weight: bold;");
        lowStockList.setPrefHeight(150);

        Button refresh = new Button("Actualizar");
        refresh.setOnAction(e -> refresh());

        HBox bottom = new HBox(16, new VBox(6, lowTitle, lowStockList));
        HBox.setHgrow(bottom.getChildren().get(0), Priority.ALWAYS);
        VBox.setVgrow(lowStockList, Priority.ALWAYS);

        root.getChildren().addAll(title, refresh, cards, salesChart, bottom);
        refresh();
    }

    private VBox card(String title, Label valueLabel) {
        Label t = new Label(title);
        valueLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        VBox box = new VBox(4, t, valueLabel);
        box.setPadding(new Insets(12));
        box.setStyle("-fx-background-color: #f4f4f4; -fx-background-radius: 8;");
        box.setPrefWidth(160);
        return box;
    }

    public void refresh() {
        try {
            BigDecimal today = dashboardDao.salesToday();
            BigDecimal month = dashboardDao.salesThisMonth();
            long orders = dashboardDao.orderCountToday();
            LocalDate now = LocalDate.now();
            BigDecimal expenses = dashboardDao.expensesBetween(now.withDayOfMonth(1), now);

            lblSalesToday.setText(formatMoney(today));
            lblSalesMonth.setText(formatMoney(month));
            lblOrdersToday.setText(String.valueOf(orders));
            lblExpensesMonth.setText(formatMoney(expenses));

            salesChart.getData().clear();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            Map<String, BigDecimal> byDay = dashboardDao.salesByDayLastDays(7);
            for (Map.Entry<String, BigDecimal> e : byDay.entrySet()) {
                series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue()));
            }
            salesChart.getData().add(series);

            lowStockList.getItems().clear();
            for (Product p : productDao.findLowStock()) {
                lowStockList.getItems().add(p.getName() + " — stock: " + p.getStock()
                        + " (mín: " + p.getMinStock() + ")");
            }
            if (lowStockList.getItems().isEmpty()) {
                lowStockList.getItems().add("Sin alertas de stock");
            }
        } catch (Exception e) {
            lblSalesToday.setText("Error DB");
            lowStockList.getItems().setAll("Error: " + e.getMessage());
        }
    }

    private String formatMoney(BigDecimal v) {
        return "R$ " + (v != null ? v.setScale(2, java.math.RoundingMode.HALF_UP) : "0.00");
    }

    public VBox getRoot() {
        return root;
    }
}
