package com.shopflow.inventory.grpc;

import com.shopflow.inventory.model.ProductEntity;
import com.shopflow.inventory.service.StockService;
import com.shopflow.inventory.service.StockService.InsufficientStockException;
import com.shopflow.inventory.service.StockService.ProductNotFoundException;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;

@Component
public class InventoryGrpcService extends InventoryServiceGrpc.InventoryServiceImplBase {

    private final StockService stock;

    public InventoryGrpcService(StockService stock) { this.stock = stock; }

    @Override
    public void reserveStock(ReserveStockRequest req, StreamObserver<ReserveStockResponse> out) {
        try {
            ProductEntity p = stock.reserve(req.getProductId(), req.getQuantity());
            out.onNext(ReserveStockResponse.newBuilder().setProductId(p.getId()).setName(p.getName())
                    .setUnitPriceCents(p.getUnitPriceCents()).setRemainingStock(p.getStock()).build());
            out.onCompleted();
        } catch (RuntimeException e) { out.onError(toStatus(e)); }
    }

    @Override
    public void releaseStock(ReleaseStockRequest req, StreamObserver<ReleaseStockResponse> out) {
        try {
            ProductEntity p = stock.release(req.getProductId(), req.getQuantity());
            out.onNext(ReleaseStockResponse.newBuilder().setRemainingStock(p.getStock()).build());
            out.onCompleted();
        } catch (RuntimeException e) { out.onError(toStatus(e)); }
    }

    /** Server streaming: one message per product. */
    @Override
    public void listProducts(ListProductsRequest req, StreamObserver<Product> out) {
        try {
            for (ProductEntity p : stock.list(req.getOnlyInStock())) {
                out.onNext(Product.newBuilder().setId(p.getId()).setName(p.getName())
                        .setUnitPriceCents(p.getUnitPriceCents()).setStock(p.getStock()).build());
            }
            out.onCompleted();
        } catch (RuntimeException e) { out.onError(toStatus(e)); }
    }

    /** Maps business exceptions to gRPC status codes. */
    private static Throwable toStatus(RuntimeException e) {
        Status s;
        if (e instanceof ProductNotFoundException) s = Status.NOT_FOUND;
        else if (e instanceof InsufficientStockException) s = Status.FAILED_PRECONDITION;
        else if (e instanceof IllegalArgumentException) s = Status.INVALID_ARGUMENT;
        else s = Status.INTERNAL;
        return s.withDescription(e.getMessage()).asRuntimeException();
    }
}
