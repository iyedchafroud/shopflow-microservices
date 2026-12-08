package com.shopflow.order.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcClientConfig {
    /** Service discovery: the host name is resolved by Docker Compose DNS. */
    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel inventoryChannel(@Value("${inventory.grpc.host}") String host, @Value("${inventory.grpc.port}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
    }
}
