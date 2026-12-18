#!/usr/bin/env bash
# Ejemplo de pedido desde la red local
HOST="${1:-localhost:8080}"

echo "== Health =="
curl -s "http://$HOST/api/health" | head -c 200
echo
echo

echo "== Productos =="
curl -s "http://$HOST/api/products" | head -c 400
echo
echo

echo "== Crear pedido =="
curl -s -X POST "http://$HOST/api/orders" \
  -H "Content-Type: application/json" \
  -d '{
    "source": "PHONE",
    "tableNumber": "5",
    "items": [
      { "productId": 1, "quantity": 1, "notes": "bien cocido" },
      { "productId": 3, "quantity": 2 }
    ]
  }'
echo
