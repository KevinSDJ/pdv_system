package com.restaurant.ui;

import com.restaurant.service.OpenFinanceService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

public class OpenFinanceView {

    private final VBox root = new VBox(12);
    private final OpenFinanceService service = new OpenFinanceService();
    private final TextArea output = new TextArea();

    public OpenFinanceView() {
        root.setPadding(new Insets(16));

        Label title = new Label("Open Finance Brasil");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Label info = new Label(
                "Integración preparada con interfaz y datos stub. En producción se requiere "
                        + "participante certificado del Open Finance Brasil o un agregador "
                        + "(Pluggy, Belvo, etc.), consentimiento OAuth2 y certificados mTLS.");
        info.setWrapText(true);

        Label status = new Label(service.statusMessage());
        status.setWrapText(true);

        Button listAccounts = new Button("Listar cuentas (stub)");
        Button listTx = new Button("Últimas transacciones (stub)");
        Button consent = new Button("URL de consentimiento (mock)");

        output.setEditable(false);
        output.setPrefRowCount(14);
        output.setWrapText(true);

        listAccounts.setOnAction(e -> {
            var accounts = service.listAccounts("stub-token");
            StringBuilder sb = new StringBuilder("Cuentas:\n");
            for (var a : accounts) {
                sb.append("- ").append(a.getBank()).append(" / ").append(a.getName())
                        .append("  saldo R$ ").append(a.getBalance()).append("\n");
            }
            output.setText(sb.toString());
        });

        listTx.setOnAction(e -> {
            var txs = service.getTransactions("acc-stub-001",
                    LocalDate.now().minusDays(30), LocalDate.now());
            StringBuilder sb = new StringBuilder("Transacciones:\n");
            for (var t : txs) {
                sb.append(t.getDate()).append("  ")
                        .append(t.getType()).append("  R$ ").append(t.getAmount())
                        .append("  ").append(t.getDescription()).append("\n");
            }
            output.setText(sb.toString());
        });

        consent.setOnAction(e -> {
            String url = service.startConsentUrl("http://localhost:8080/openfinance/callback");
            output.setText("Abre esta URL en el navegador (mock):\n\n" + url
                    + "\n\nEn producción el usuario autoriza el consentimiento y recibes un code/token.");
        });

        root.getChildren().addAll(title, info, status, listAccounts, listTx, consent, output);
    }

    public VBox getRoot() {
        return root;
    }
}
