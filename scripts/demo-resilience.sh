#!/usr/bin/env bash
# Resilience demo using a SIMULATED OUTAGE.
GW=${GW:-http://localhost:8080}
order() { curl -s -X POST $GW/api/v1/orders -H 'Content-Type: application/json' -d "{\"customerName\":\"Demo\",\"productId\":$1,\"quantity\":1,\"cardNumber\":\"4111111111111111\"}"; echo; }

echo ">> Payment service (SOAP) down: 3 retries with backoff, then FALLBACK => PENDING_PAYMENT (order accepted)"
docker compose stop payment-service
order 3
echo ">> Repeated failures: the circuit breaker goes OPEN (instant responses)"
order 3; order 3; order 3
curl -s http://localhost:8081/actuator/circuitbreakers; echo
docker compose start payment-service

echo ">> Inventory (gRPC) down: 2s deadline + circuit breaker => clean 503 (no hanging)"
docker compose stop inventory-service
order 3
curl -s -o /dev/null -w "GET /products -> %{http_code}\n" $GW/api/v1/products
docker compose start inventory-service
echo ">> See the logs: docker compose logs order-service | grep -i fallback"
