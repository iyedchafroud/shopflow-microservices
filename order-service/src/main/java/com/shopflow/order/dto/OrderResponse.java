package com.shopflow.order.dto;

import com.shopflow.order.domain.Order;
import com.shopflow.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(Long id, String customerName, Long productId, int quantity, BigDecimal totalAmount,
                            OrderStatus status, String paymentId, Instant createdAt) {
    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getCustomerName(), o.getProductId(), o.getQuantity(),
                o.getTotalAmount(), o.getStatus(), o.getPaymentId(), o.getCreatedAt());
    }
}
