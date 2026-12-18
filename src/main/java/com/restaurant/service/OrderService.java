package com.restaurant.service;

import com.restaurant.dao.OrderDao;
import com.restaurant.dao.ProductDao;
import com.restaurant.model.Order;
import com.restaurant.model.OrderItem;
import com.restaurant.model.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderService {

    private final OrderDao orderDao = new OrderDao();
    private final ProductDao productDao = new ProductDao();
    private final PrintService printService = new PrintService();
    private static final AtomicInteger SEQ = new AtomicInteger(1);

    public Order receiveOrder(String source, String tableNumber, String notes,
                              List<Map<String, Object>> rawItems) throws Exception {
        if (rawItems == null || rawItems.isEmpty()) {
            throw new IllegalArgumentException("El pedido no tiene ítems");
        }

        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setSource(source != null ? source : "PHONE");
        order.setTableNumber(tableNumber);
        order.setNotes(notes);
        order.setStatus("RECEIVED");

        List<OrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Map<String, Object> raw : rawItems) {
            long productId = ((Number) raw.get("productId")).longValue();
            int qty = ((Number) raw.get("quantity")).intValue();
            String itemNotes = raw.get("notes") != null ? raw.get("notes").toString() : null;

            Product product = productDao.findById(productId)
                    .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado: " + productId));
            if (!product.isActive()) {
                throw new IllegalArgumentException("Producto inactivo: " + product.getName());
            }
            if (product.getStock() < qty) {
                throw new IllegalArgumentException("Stock insuficiente: " + product.getName()
                        + " (disponible " + product.getStock() + ")");
            }

            OrderItem item = new OrderItem();
            item.setProductId(productId);
            item.setProduct(product);
            item.setQuantity(qty);
            item.setUnitPrice(product.getPrice());
            item.setNotes(itemNotes);
            items.add(item);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        }

        order.setItems(items);
        order.setTotal(total);

        orderDao.createWithItems(order);

        try {
            orderDao.updateStatus(order.getId(), "PRINTING");
            printService.routeAndPrint(order);
            orderDao.updateStatus(order.getId(), "DONE");
            order.setStatus("DONE");
        } catch (Exception printEx) {
            orderDao.updateStatus(order.getId(), "RECEIVED");
            order.setStatus("RECEIVED");
            // El pedido queda registrado; se puede reimprimir desde la UI
            System.err.println("[ORDER] Pedido guardado pero impresión falló: " + printEx.getMessage());
            throw new Exception("Pedido " + order.getOrderNumber()
                    + " guardado, pero falló la impresión: " + printEx.getMessage(), printEx);
        }

        return order;
    }

    public void reprint(long orderId) throws Exception {
        Order order = orderDao.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado"));
        printService.routeAndPrint(order);
        orderDao.updateStatus(orderId, "DONE");
    }

    public List<Order> recent(int limit) throws Exception {
        return orderDao.findRecent(limit);
    }

    private String generateOrderNumber() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        return "P" + ts + "-" + SEQ.getAndIncrement();
    }
}
