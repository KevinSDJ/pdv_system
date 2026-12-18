#!/usr/bin/env bash

docker run -d \
  --name mi-postgres \
  -e POSTGRES_USER=resto \
  -e POSTGRES_PASSWORD=resto123 \
  -p 5432:5432 \
  -v /home/kevinsdj/Escritorio/restaurant_sys/restaurant-pos/db/schema.sql:/docker-entrypoint-initdb.d/schema.sql \
  postgres:16-alpine