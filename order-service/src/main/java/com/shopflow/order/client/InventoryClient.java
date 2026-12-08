package com.shopflow.order.client;

import com.shopflow.inventory.grpc.*;
import com.shopflow.order.dto.ProductResponse;
import com.shopflow.order.exception.BusinessException;
import com.shopflow.order.exception.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** gRPC client for inventory-service. Deadline on every call + circuit breaker (no retry: reserving is not idempotent). */
@Component
public class InventoryClient {
    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);
    private final InventoryServiceGrpc.InventoryServiceBlockingStub stub;
    private final long deadlineMs;

    public InventoryClient(ManagedChannel channel, @Value("${inventory.grpc.deadline-ms}") long deadlineMs) {
        this.stub = InventoryServiceGrpc.newBlockingStub(channel);
        this.deadlineMs = deadlineMs;
    }

    private InventoryServiceGrpc.InventoryServiceBlockingStub withDeadline() {
        return stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS);
    }

    @CircuitBreaker(name = "inventory", fallbackMethod = "reserveFallback")
    public ReservedItem reserve(long productId, int quantity) {
        try {
            ReserveStockResponse r = withDeadline().reserveStock(
                    ReserveStockRequest.newBuilder().setProductId(productId).setQuantity(quantity).build());
            return new ReservedItem(r.getProductId(), r.getName(), r.getUnitPriceCents(), r.getRemainingStock());
        } catch (StatusRuntimeException e) { throw translate(e); }
    }

    /** "Best effort" compensation: we only log if the inventory is unreachable. */
    public void release(long productId, int quantity) {
        try {
            withDeadline().releaseStock(ReleaseStockRequest.newBuilder().setProductId(productId).setQuantity(quantity).build());
        } catch (StatusRuntimeException e) {
            log.warn("Could not release stock for product {} ({}): manual reconciliation needed", productId, e.getStatus());
        }
    }

    /** Consumes the server stream and aggregates it into a list. */
    @CircuitBreaker(name = "inventory", fallbackMethod = "listFallback")
    public List<ProductResponse> listProducts(boolean onlyInStock) {
        try {
            Iterator<Product> it = withDeadline().listProducts(ListProductsRequest.newBuilder().setOnlyInStock(onlyInStock).build());
            List<ProductResponse> out = new ArrayList<>();
            while (it.hasNext()) {
                Product p = it.next();
                out.add(new ProductResponse(p.getId(), p.getName(), BigDecimal.valueOf(p.getUnitPriceCents(), 2), p.getStock()));
            }
            return out;
        } catch (StatusRuntimeException e) { throw translate(e); }
    }

    /** Functional gRPC statuses -> BusinessException; everything else (UNAVAILABLE, DEADLINE_EXCEEDED...) -> technical failure. */
    private static RuntimeException translate(StatusRuntimeException e) {
        String desc = e.getStatus().getDescription();
        return switch (e.getStatus().getCode()) {
            case NOT_FOUND -> new BusinessException(HttpStatus.NOT_FOUND, desc);
            case FAILED_PRECONDITION -> new BusinessException(HttpStatus.CONFLICT, desc);
            case INVALID_ARGUMENT -> new BusinessException(HttpStatus.BAD_REQUEST, desc);
            default -> new ServiceUnavailableException("inventory-service unavailable (" + e.getStatus().getCode() + ")", e);
        };
    }

    // ---- fallback methods (called by Resilience4j) ----
    @SuppressWarnings("unused")
    public ReservedItem reserveFallback(long productId, int quantity, Throwable t) { throw asUnavailable(t); }

    @SuppressWarnings("unused")
    public List<ProductResponse> listFallback(boolean onlyInStock, Throwable t) { throw asUnavailable(t); }

    private static RuntimeException asUnavailable(Throwable t) {
        if (t instanceof BusinessException b) return b;
        log.warn("Inventory fallback triggered: {}", t.toString());
        return new ServiceUnavailableException("Inventory service temporarily unavailable, please retry later", t);
    }
}
