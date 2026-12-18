# Restaurant POS — JavaFX + Servidor embebido + PostgreSQL

Aplicación **local** para restaurantes:

- **JavaFX** (interfaz desktop de administración)
- **Servidor HTTP embebido (Jetty)** para que teléfonos/tablets envíen pedidos
- **PostgreSQL** como base de datos
- **Impresión ESC/POS** por Ethernet (puerto 9100) a cocina / bar / caja
- **Open Finance Brasil** preparado con stubs (listo para conectar agregador o participante certificado)

## Requisitos

- Java **21+**
- Maven **3.9+**
- PostgreSQL **14+**
- Impresoras térmicas de red compatibles ESC/POS (misma LAN, IP fija recomendada)

## 1. Base de datos

```bash
# Como superusuario postgres
psql -U postgres -f db/schema.sql
```

O manualmente:

```sql
CREATE USER resto WITH PASSWORD 'resto123';
CREATE DATABASE restaurant_pos OWNER resto;
\c restaurant_pos
-- ejecutar el resto de db/schema.sql (tablas + datos de ejemplo)
```

Ajusta usuario/clave en:

`src/main/resources/application.properties`

```properties
db.url=jdbc:postgresql://localhost:5432/restaurant_pos
db.user=resto
db.password=resto123
server.port=8080
```

## 2. Compilar y ejecutar

```bash
mvn clean package
mvn javafx:run
```

O con el JAR sombreado (puede requerir módulos JavaFX en el classpath según tu JDK):

```bash
mvn clean package
java --module-path $PATH_TO_JAVAFX/lib --add-modules javafx.controls,javafx.graphics,javafx.fxml \
  -cp target/restaurant-pos-1.0.0.jar com.restaurant.RestaurantApp
```

En muchos entornos con Maven es más simple:

```bash
mvn javafx:run
```

## 3. API para teléfonos (misma red)

Base: `http://IP_DEL_SERVIDOR:8080`

| Método | Ruta | Descripción |
|--------|------|-------------|
| GET | `/api/health` | Estado del servicio |
| GET | `/api/products` | Catálogo activo |
| POST | `/api/orders` | Crear pedido e imprimir |
| GET | `/api/orders/recent?limit=20` | Pedidos recientes |

### Ejemplo POST `/api/orders`

```json
{
  "source": "PHONE",
  "tableNumber": "12",
  "notes": "Sin cebolla en el burger",
  "items": [
    { "productId": 1, "quantity": 2, "notes": "punto medio" },
    { "productId": 3, "quantity": 1 }
  ]
}
```

Respuesta típica:

```json
{
  "orderId": 15,
  "orderNumber": "P20261216-185100-1",
  "status": "DONE",
  "total": 65.80
}
```

Si la impresión falla, el pedido **sí se guarda** y puedes **reimprimir** desde la pestaña Pedidos.

## 4. Impresoras ESC/POS

1. Abre la pestaña **Impresoras**
2. Configura IP, puerto (9100) y rol:
   - `KITCHEN` — cocina
   - `BAR` — bar
   - `CASHIER` — caja
3. Usa **Probar impresión**
4. En cada producto elige `print_target` (KITCHEN / BAR / CASHIER)

El sistema agrupa los ítems del pedido por destino y envía un ticket a cada impresora activa de ese rol.

## 5. Pantallas desktop

- **Dashboard** — ventas hoy/mes, pedidos, gastos, gráfico 7 días, alertas de stock
- **Productos** — alta/edición, precio, costo, stock, destino de impresión
- **Impresoras** — IP por rol + prueba ESC/POS
- **Pedidos** — listado y reimpresión
- **Proveedores** / **Acreedores**
- **Open Finance** — cuentas y movimientos stub + URL de consentimiento mock

## 6. Open Finance Brasil

El módulo `OpenFinanceService` es un **stub**.

Para producción:

1. Contrata un agregador (Pluggy, Belvo, etc.) **o** regístrate como participante en el Open Finance Brasil
2. Implementa OAuth2 + consentimientos + mTLS
3. Sustituye los métodos stub por llamadas reales
4. Activa `openfinance.enabled=true` en `application.properties`

## 7. Estructura del proyecto

```
restaurant-pos/
├── pom.xml
├── README.md
├── db/schema.sql
├── src/main/resources/application.properties
└── src/main/java/com/restaurant/
    ├── RestaurantApp.java
    ├── api/ApiServer.java
    ├── config/
    ├── dao/
    ├── model/
    ├── service/   (Order, Print, OpenFinance)
    └── ui/        (Dashboard, Productos, Impresoras, ...)
```

## 8. Notas de red

- El servidor escucha en `0.0.0.0:8080` (accesible en la LAN)
- Las impresoras deben estar en la misma red
- Reserva IPs por DHCP o configura estáticas
- Firewall: permite TCP 8080 (API) y 9100 hacia las impresoras

## 9. Seguridad (recomendado antes de producción)

- Añadir token/API key en los endpoints
- HTTPS interno o VPN
- Usuarios y roles en la app desktop
- Backups automáticos de PostgreSQL

---

Desarrollado como base local lista para extender.
