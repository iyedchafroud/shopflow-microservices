# Subject sheet: ShopFlow

**Business problem.** An online store must take orders reliably: check and reserve stock, collect payment from an external
provider, and stay available even if one component fails. Web/mobile clients only use a simple API; internal exchanges must be fast.

**Microservices and styles.**
| Service | Responsibility | Style | Reason |
|---|---|---|---|
| order-service | Order lifecycle, orchestration | REST | Exposure to web/mobile clients |
| inventory-service | Product catalog, stock reservation/release | gRPC | Fast internal calls + catalog streaming |
| payment-service | Payment collection (bank partner simulation) | SOAP | Interoperability with a legacy system, XSD/WSDL contract |
| api-gateway | Routing, single entry point | HTTP | Decouples clients from services |

**Diagram.** Client → api-gateway → order-service → (gRPC) inventory-service [H2]; order-service → (SOAP) payment-service [H2]; order-service → PostgreSQL.
Business resources: Order, Product, Payment. Real calls: REST→gRPC and REST→SOAP.
