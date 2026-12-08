# Report: ShopFlow (SOA Architecture and Web Services)

> Export to PDF (e.g. `pandoc rapport.md -o rapport.pdf`). Add your own screenshots and measurements to reach 8-12 pages.

## 1. Problem addressed
ShopFlow handles an online store's ordering flow: browse the catalog, reserve stock, pay, cancel. The subject is deliberately split
into three business resources (Order, Product/stock, Payment) to justify three autonomous services and three exposure styles.

## 2. Architecture and service split
Four application containers plus a PostgreSQL database, on a dedicated Compose network `shopflow-net` (service discovery through Compose DNS).
Each service owns its storage (PostgreSQL for orders, an H2 file on a volume for inventory and payment): no shared database,
so no coupling through data. The gateway is the only entry point for clients.
*(Insert the README diagram here.)*

## 3. Protocol justification
- **REST (order-service)**: `orders` is a natural resource, HTTP verbs and status codes, universal caching and tooling, suited to browsers and mobile apps. OpenAPI documents the contract.
- **gRPC (inventory-service)**: a frequent, latency-sensitive internal call; typed `.proto` contract; HTTP/2; **server streaming** sends the catalog product by product instead of one large message. Statuses: NOT_FOUND, FAILED_PRECONDITION, INVALID_ARGUMENT.
- **SOAP (payment-service)**: simulates a payment provider / legacy system that imposes a formal contract. Contract-first approach: XSD → JAXB classes → generated WSDL; business errors are returned as a **SOAP Fault**.

## 4. Integration and resilience
`order-service` calls `inventory-service` over gRPC and `payment-service` over SOAP.
- Explicit timeouts: 2 s gRPC deadline, 3 s SOAP timeout, gateway timeouts.
- gRPC: circuit breaker only (reserving is not idempotent, so a retry could reserve twice); fallback = a clear 503 error.
- SOAP: retry with exponential backoff (500 ms ×2, 3 attempts) + circuit breaker; payment is **idempotent per orderId**, which makes the retry safe; fallback = order set to `PENDING_PAYMENT`.
- Business errors (404, 409, SOAP Fault) are excluded from the circuit breaker's failure count: a bad input is not an outage.
- Compensation: if payment is declined, the reserved stock is released.
Demonstration: `scripts/demo-resilience.sh` (stops `payment-service`, then `inventory-service`).

## 5. Containerization and cloud-native
Multi-stage Dockerfiles (Maven build → Alpine JRE, non-root user). Compose: network, named volumes, healthchecks (Actuator / `pg_isready`),
`depends_on: service_healthy`. Configuration through environment variables, logs on stdout, stateless services (state lives in the databases/volumes).

## 6. Tests
Unit: stock logic, payment logic (idempotency, decline), orchestration (confirmation, decline, fallback, cancellation).
Integration: gRPC (real server, unary + streaming + status codes), SOAP (real XML request + Fault), REST (MockMvc + H2, 201/400/404/503).

## 7. Difficulties encountered
*(Personalize)* contract-first code generation (protoc, XJC) inside Docker (Debian image required for `protoc`); retry vs idempotency;
translating gRPC statuses and SOAP Faults into consistent HTTP codes; container startup order.

## 8. Limits and improvements
JWT/OAuth2 security on the gateway; an asynchronous event (RabbitMQ/Kafka) to replay `PENDING` payments; distributed tracing (Micrometer + OpenTelemetry);
TLS on gRPC; contract tests (Pact); GitHub Actions CI; Kubernetes manifests.
