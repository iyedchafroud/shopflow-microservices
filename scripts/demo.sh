#!/usr/bin/env bash
# Manual test scenarios (stack started with `docker compose up --build`).
# Requirements: curl; optional: grpcurl (https://github.com/fullstorydev/grpcurl), jq
GW=${GW:-http://localhost:8080}
hr() { printf '\n\033[1m== %s\033[0m\n' "$1"; }

hr "1. REST (via gateway) -> catalog (REST -> gRPC server-streaming)"
curl -s $GW/api/v1/products; echo

hr "2. REST -> gRPC (reservation) -> SOAP (payment): order accepted => 201 CONFIRMED"
curl -s -i -X POST $GW/api/v1/orders -H 'Content-Type: application/json' \
  -d '{"customerName":"Alice","productId":2,"quantity":1,"cardNumber":"4111111111111111"}'; echo

hr "3. Card declined (ends with 0000) => PAYMENT_DECLINED + stock released (compensation)"
curl -s -X POST $GW/api/v1/orders -H 'Content-Type: application/json' \
  -d '{"customerName":"Bob","productId":2,"quantity":1,"cardNumber":"4111111111110000"}'; echo

hr "4. REST errors: validation 400, not found 404, insufficient stock 409, unknown product 404"
curl -s -X POST $GW/api/v1/orders -H 'Content-Type: application/json' -d '{"customerName":"","productId":1,"quantity":0,"cardNumber":"1"}'; echo
curl -s -o /dev/null -w "GET /orders/9999 -> %{http_code}\n" $GW/api/v1/orders/9999
curl -s -X POST $GW/api/v1/orders -H 'Content-Type: application/json' -d '{"customerName":"C","productId":1,"quantity":100,"cardNumber":"4111111111111111"}'; echo
curl -s -X POST $GW/api/v1/orders -H 'Content-Type: application/json' -d '{"customerName":"C","productId":999,"quantity":1,"cardNumber":"4111111111111111"}'; echo

hr "5. CRUD: list, read, update (PUT), cancel (DELETE => 204)"
curl -s $GW/api/v1/orders; echo
curl -s -X PUT $GW/api/v1/orders/1 -H 'Content-Type: application/json' -d '{"customerName":"Alice Martin"}'; echo
curl -s -o /dev/null -w "DELETE /orders/1 -> %{http_code}\n" -X DELETE $GW/api/v1/orders/1

hr "6. Direct SOAP (partner): ProcessPayment, then SOAP Fault (negative amount)"
ENV='<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:pay="http://shopflow.example.com/payments"><soapenv:Body>%s</soapenv:Body></soapenv:Envelope>'
curl -s -H 'Content-Type: text/xml' http://localhost:8083/ws -d "$(printf "$ENV" '<pay:ProcessPaymentRequest><pay:orderId>777</pay:orderId><pay:amount>10.00</pay:amount><pay:cardNumber>4111111111111111</pay:cardNumber></pay:ProcessPaymentRequest>')"; echo
curl -s -H 'Content-Type: text/xml' http://localhost:8083/ws -d "$(printf "$ENV" '<pay:ProcessPaymentRequest><pay:orderId>778</pay:orderId><pay:amount>-5</pay:amount><pay:cardNumber>4111111111111111</pay:cardNumber></pay:ProcessPaymentRequest>')"; echo
curl -s http://localhost:8083/ws/payments.wsdl | head -c 300; echo

hr "7. Direct gRPC (grpcurl): streaming + unary + NOT_FOUND status"
if command -v grpcurl >/dev/null; then
  grpcurl -plaintext -import-path contracts/grpc -proto inventory.proto -d '{"only_in_stock":true}' localhost:9090 shopflow.inventory.v1.InventoryService/ListProducts
  grpcurl -plaintext -import-path contracts/grpc -proto inventory.proto -d '{"product_id":3,"quantity":1}' localhost:9090 shopflow.inventory.v1.InventoryService/ReserveStock
  grpcurl -plaintext -import-path contracts/grpc -proto inventory.proto -d '{"product_id":999,"quantity":1}' localhost:9090 shopflow.inventory.v1.InventoryService/ReserveStock
else echo "(grpcurl not installed: step skipped)"; fi

hr "8. Health (Actuator) and circuit breakers"
curl -s $GW/actuator/health; echo
curl -s http://localhost:8081/actuator/circuitbreakers; echo
