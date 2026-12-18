package com.restaurant.service;

import com.restaurant.config.AppConfig;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Stub de Open Finance Brasil.
 *
 * En producción se integra con:
 * - Participantes certificados del Open Finance Brasil
 * - Agregadores (Pluggy, Belvo, etc.) que abstraen el consentimiento OAuth2
 * - Certificados ICP-Brasil y registro en el Directory
 *
 * Esta clase expone la interfaz mínima y datos de ejemplo para desarrollo local.
 */
public class OpenFinanceService {

    public boolean isEnabled() {
        return AppConfig.getBoolean("openfinance.enabled", false);
    }

    public String getProvider() {
        return AppConfig.get("openfinance.provider", "stub");
    }

    /** URL de autorización de consentimiento (mock). */
    public String startConsentUrl(String redirectUri) {
        return "https://auth.openfinance.example/authorize?client_id=STUB"
                + "&redirect_uri=" + redirectUri
                + "&state=" + UUID.randomUUID()
                + "&scope=accounts balances transactions";
    }

    public List<BankAccount> listAccounts(String consentToken) {
        // Stub
        List<BankAccount> list = new ArrayList<>();
        BankAccount a = new BankAccount();
        a.setId("acc-stub-001");
        a.setName("Conta Corrente Stub");
        a.setBank("Banco Exemplo S.A.");
        a.setType("CACC");
        a.setBalance(new BigDecimal("12580.45"));
        list.add(a);
        return list;
    }

    public List<BankTransaction> getTransactions(String accountId, LocalDate from, LocalDate to) {
        List<BankTransaction> list = new ArrayList<>();
        BankTransaction t = new BankTransaction();
        t.setId("tx-001");
        t.setAccountId(accountId);
        t.setDate(LocalDate.now().minusDays(1));
        t.setAmount(new BigDecimal("350.00"));
        t.setType("CREDIT");
        t.setDescription("Recebimento PIX - Cliente Mesa 12");
        list.add(t);

        BankTransaction t2 = new BankTransaction();
        t2.setId("tx-002");
        t2.setAccountId(accountId);
        t2.setDate(LocalDate.now().minusDays(2));
        t2.setAmount(new BigDecimal("-890.00"));
        t2.setType("DEBIT");
        t2.setDescription("Pagamento fornecedor - Alimentos");
        list.add(t2);
        return list;
    }

    public String statusMessage() {
        if (!isEnabled()) {
            return "Open Finance deshabilitado (openfinance.enabled=false). "
                    + "Active y configure credenciales de un participante o agregador certificado.";
        }
        return "Proveedor: " + getProvider() + " (modo stub). "
                + "Reemplace OpenFinanceService por implementación real con OAuth2 + mTLS.";
    }

    public static class BankAccount {
        private String id;
        private String name;
        private String bank;
        private String type;
        private BigDecimal balance;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getBank() { return bank; }
        public void setBank(String bank) { this.bank = bank; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public BigDecimal getBalance() { return balance; }
        public void setBalance(BigDecimal balance) { this.balance = balance; }
    }

    public static class BankTransaction {
        private String id;
        private String accountId;
        private LocalDate date;
        private BigDecimal amount;
        private String type;
        private String description;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        public String getAccountId() { return accountId; }
        public void setAccountId(String accountId) { this.accountId = accountId; }
        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
    }
}
