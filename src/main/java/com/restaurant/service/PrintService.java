package com.restaurant.service;

import com.restaurant.config.AppConfig;
import com.restaurant.dao.PrinterDao;
import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.model.Printer;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.Charset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Impresión ESC/POS por TCP (puerto 9100 típico de impresoras térmicas de red).
 */
public class PrintService {

    private final PrinterDao printerDao = new PrinterDao();
    private final Charset charset = Charset.forName(AppConfig.get("print.charset", "ISO-8859-1"));
    private final int retries = AppConfig.getInt("print.retry.count", 2);

    public void routeAndPrint(Order order) throws Exception {
        Map<String, List<OrderItem>> byTarget = new LinkedHashMap<>();
        for (OrderItem item : order.getItems()) {
            String target = "KITCHEN";
            if (item.getProduct() != null && item.getProduct().getPrintTarget() != null) {
                target = item.getProduct().getPrintTarget();
            }
            byTarget.computeIfAbsent(target, k -> new ArrayList<>()).add(item);
        }

        List<String> errors = new ArrayList<>();
        for (Map.Entry<String, List<OrderItem>> e : byTarget.entrySet()) {
            String role = e.getKey();
            List<Printer> printers = printerDao.findActiveByRole(role);
            if (printers.isEmpty()) {
                errors.add("Sin impresora activa para rol: " + role);
                continue;
            }
            String ticket = buildTicket(order, e.getValue(), role);
            Exception last = null;
            boolean ok = false;
            for (Printer printer : printers) {
                try {
                    sendRaw(printer.getIp(), printer.getPort(), ticket);
                    ok = true;
                    System.out.println("[PRINT] OK -> " + printer + " pedido " + order.getOrderNumber());
                    break;
                } catch (Exception ex) {
                    last = ex;
                    System.err.println("[PRINT] Fallo " + printer + ": " + ex.getMessage());
                }
            }
            if (!ok && last != null) {
                errors.add(role + ": " + last.getMessage());
            }
        }
        if (!errors.isEmpty()) {
            throw new Exception("Errores de impresión: " + String.join("; ", errors));
        }
    }

    public void testPrint(Printer printer) throws Exception {
        String text = """
                === PRUEBA DE IMPRESION ===
                Impresora: %s
                IP: %s:%d
                Rol: %s
                ----------------------
                Si ves este texto, la
                conexion ESC/POS funciona.
                
                
                
                """.formatted(printer.getName(), printer.getIp(), printer.getPort(), printer.getRole());
        sendRaw(printer.getIp(), printer.getPort(), text);
    }

    public void sendRaw(String ip, int port, String text) throws Exception {
        byte[] init = new byte[]{0x1B, 0x40};           // ESC @
        byte[] cut = new byte[]{0x1D, 0x56, 0x00};      // GS V 0 (full cut)
        byte[] body = text.getBytes(charset);

        Exception last = null;
        for (int i = 0; i <= retries; i++) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(ip, port), 3000);
                socket.setSoTimeout(5000);
                try (OutputStream out = socket.getOutputStream()) {
                    out.write(init);
                    out.write(body);
                    out.write("\n\n\n".getBytes(charset));
                    out.write(cut);
                    out.flush();
                }
                return;
            } catch (Exception e) {
                last = e;
                Thread.sleep(200L * (i + 1));
            }
        }
        throw last != null ? last : new Exception("No se pudo imprimir en " + ip + ":" + port);
    }

    private String buildTicket(Order order, List<OrderItem> items, String role) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append("================================\n");
        sb.append("   ").append(role).append("\n");
        sb.append("================================\n");
        sb.append("Pedido: ").append(order.getOrderNumber()).append("\n");
        if (order.getTableNumber() != null && !order.getTableNumber().isBlank()) {
            sb.append("Mesa:   ").append(order.getTableNumber()).append("\n");
        }
        sb.append("Origen: ").append(order.getSource()).append("\n");
        if (order.getCreatedAt() != null) {
            sb.append("Hora:   ").append(fmt.format(order.getCreatedAt())).append("\n");
        }
        sb.append("--------------------------------\n");
        for (OrderItem item : items) {
            String name = item.getProduct() != null ? item.getProduct().getName() : ("#" + item.getProductId());
            sb.append(item.getQuantity()).append("x ").append(name).append("\n");
            if (item.getNotes() != null && !item.getNotes().isBlank()) {
                sb.append("   >> ").append(item.getNotes()).append("\n");
            }
        }
        sb.append("--------------------------------\n");
        if (order.getNotes() != null && !order.getNotes().isBlank()) {
            sb.append("Nota pedido: ").append(order.getNotes()).append("\n");
        }
        sb.append("================================\n");
        return sb.toString();
    }
}
