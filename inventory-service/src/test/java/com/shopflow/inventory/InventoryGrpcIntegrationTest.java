package com.shopflow.inventory;

import com.shopflow.inventory.grpc.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** gRPC integration test: real server on a random port + real client. */
@SpringBootTest(properties = {"grpc.server.port=0", "spring.datasource.url=jdbc:h2:mem:inv", "spring.jpa.hibernate.ddl-auto=create-drop"})
class InventoryGrpcIntegrationTest {
    @Autowired GrpcServerRunner runner;
    ManagedChannel channel;
    InventoryServiceGrpc.InventoryServiceBlockingStub stub;

    @BeforeEach void setUp() {
        channel = ManagedChannelBuilder.forAddress("localhost", runner.getPort()).usePlaintext().build();
        stub = InventoryServiceGrpc.newBlockingStub(channel);
    }
    @AfterEach void tearDown() { channel.shutdownNow(); }

    @Test void serverStreamingReturnsCatalog() {
        List<Product> products = new ArrayList<>();
        stub.listProducts(ListProductsRequest.newBuilder().build()).forEachRemaining(products::add);
        assertTrue(products.size() >= 3);
    }
    @Test void unaryReserveDecreasesStock() {
        int before = 0;
        var it = stub.listProducts(ListProductsRequest.newBuilder().build());
        while (it.hasNext()) { Product p = it.next(); if (p.getId() == 1) before = p.getStock(); }
        var r = stub.reserveStock(ReserveStockRequest.newBuilder().setProductId(1).setQuantity(1).build());
        assertEquals(before - 1, r.getRemainingStock());
    }
    @Test void unknownProductGivesNotFound() {
        var e = assertThrows(StatusRuntimeException.class,
                () -> stub.reserveStock(ReserveStockRequest.newBuilder().setProductId(999).setQuantity(1).build()));
        assertEquals(Status.Code.NOT_FOUND, e.getStatus().getCode());
    }
    @Test void tooMuchGivesFailedPrecondition() {
        var e = assertThrows(StatusRuntimeException.class,
                () -> stub.reserveStock(ReserveStockRequest.newBuilder().setProductId(2).setQuantity(10_000).build()));
        assertEquals(Status.Code.FAILED_PRECONDITION, e.getStatus().getCode());
    }
}
