package com.shopflow.inventory.grpc;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** Starts/stops the gRPC server with the Spring lifecycle. */
@Component
public class GrpcServerRunner implements SmartLifecycle {
    private static final Logger log = LoggerFactory.getLogger(GrpcServerRunner.class);
    private final Server server;
    private volatile boolean running;

    public GrpcServerRunner(InventoryGrpcService service, @Value("${grpc.server.port}") int port) {
        this.server = ServerBuilder.forPort(port).addService(service).build();
    }

    @Override public void start() {
        try { server.start(); running = true; log.info("gRPC server started on port {}", server.getPort()); }
        catch (IOException e) { throw new IllegalStateException("Cannot start gRPC server", e); }
    }

    @Override public void stop() {
        server.shutdown();
        try { server.awaitTermination(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        running = false;
    }

    @Override public boolean isRunning() { return running; }
    public int getPort() { return server.getPort(); }
}
