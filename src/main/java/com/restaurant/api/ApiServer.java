package com.restaurant.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.restaurant.config.AppConfig;
import com.restaurant.dao.ProductDao;
import com.restaurant.model.Order;
import com.restaurant.model.Product;
import com.restaurant.service.OrderService;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Servidor HTTP embebido (Jetty) para que teléfonos / tablets envíen pedidos.
 *
 * Endpoints:
 *   GET  /api/health
 *   GET  /api/products
 *   POST /api/orders
 *   GET  /api/orders/recent
 */
public class ApiServer {

    private final Server server;
    private final ObjectMapper mapper;
    private final OrderService orderService = new OrderService();
    private final ProductDao productDao = new ProductDao();

    public ApiServer() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());

        server = new Server();
        ServerConnector connector = new ServerConnector(server);
        connector.setHost(AppConfig.serverHost());
        connector.setPort(AppConfig.serverPort());
        server.addConnector(connector);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath("/");
        server.setHandler(context);

        context.addServlet(new ServletHolder(new HealthServlet()), "/api/health");
        context.addServlet(new ServletHolder(new ProductsServlet()), "/api/products");
        context.addServlet(new ServletHolder(new OrdersServlet()), "/api/orders");
        context.addServlet(new ServletHolder(new RecentOrdersServlet()), "/api/orders/recent");
    }

    public void start() throws Exception {
        server.start();
        System.out.println("[API] Servidor HTTP en http://" + AppConfig.serverHost()
                + ":" + AppConfig.serverPort());
    }

    public void stop() throws Exception {
        if (server != null) {
            server.stop();
            System.out.println("[API] Servidor detenido");
        }
    }

    private void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json; charset=UTF-8");
        resp.setCharacterEncoding("UTF-8");
        // CORS básico para apps móviles en la LAN
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
        mapper.writeValue(resp.getOutputStream(), body);
    }

    private void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        Map<String, Object> err = new HashMap<>();
        err.put("error", message);
        writeJson(resp, status, err);
    }

    private class HealthServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            Map<String, Object> m = new HashMap<>();
            m.put("status", "UP");
            m.put("service", "restaurant-pos");
            writeJson(resp, 200, m);
        }

        @Override
        protected void doOptions(HttpServletRequest req, HttpServletResponse resp) {
            resp.setHeader("Access-Control-Allow-Origin", "*");
            resp.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
            resp.setStatus(204);
        }
    }

    private class ProductsServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            try {
                List<Product> products = productDao.findAll(true);
                writeJson(resp, 200, products);
            } catch (Exception e) {
                writeError(resp, 500, e.getMessage());
            }
        }

        @Override
        protected void doOptions(HttpServletRequest req, HttpServletResponse resp) {
            resp.setHeader("Access-Control-Allow-Origin", "*");
            resp.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
            resp.setStatus(204);
        }
    }

    private class OrdersServlet extends HttpServlet {
        @Override
        protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            try {
                String body = req.getReader().lines().collect(Collectors.joining("\n"));
                @SuppressWarnings("unchecked")
                Map<String, Object> json = mapper.readValue(body, Map.class);

                String source = json.get("source") != null ? json.get("source").toString() : "PHONE";
                String table = json.get("tableNumber") != null ? json.get("tableNumber").toString() : null;
                String notes = json.get("notes") != null ? json.get("notes").toString() : null;

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> items = (List<Map<String, Object>>) json.get("items");

                Order order = orderService.receiveOrder(source, table, notes, items);

                Map<String, Object> result = new HashMap<>();
                result.put("orderId", order.getId());
                result.put("orderNumber", order.getOrderNumber());
                result.put("status", order.getStatus());
                result.put("total", order.getTotal());
                writeJson(resp, 201, result);
            } catch (IllegalArgumentException e) {
                writeError(resp, 400, e.getMessage());
            } catch (Exception e) {
                // Puede ser pedido guardado con error de impresión
                writeError(resp, 502, e.getMessage());
            }
        }

        @Override
        protected void doOptions(HttpServletRequest req, HttpServletResponse resp) {
            resp.setHeader("Access-Control-Allow-Origin", "*");
            resp.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
            resp.setStatus(204);
        }
    }

    private class RecentOrdersServlet extends HttpServlet {
        @Override
        protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
            try {
                int limit = 20;
                String q = req.getParameter("limit");
                if (q != null) {
                    try { limit = Integer.parseInt(q); } catch (NumberFormatException ignored) {}
                }
                writeJson(resp, 200, orderService.recent(limit));
            } catch (Exception e) {
                writeError(resp, 500, e.getMessage());
            }
        }

        @Override
        protected void doOptions(HttpServletRequest req, HttpServletResponse resp) {
            resp.setHeader("Access-Control-Allow-Origin", "*");
            resp.setHeader("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
            resp.setStatus(204);
        }
    }
}
