package com.shopflow.payment.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
public class PaymentEntity {
    @Id private String id;
    @Column(unique = true) private long orderId;
    private BigDecimal amount;
    private String status;
    private Instant createdAt = Instant.now();

    protected PaymentEntity() {}
    public PaymentEntity(String id, long orderId, BigDecimal amount, String status) {
        this.id = id; this.orderId = orderId; this.amount = amount; this.status = status;
    }
    public String getId() { return id; }
    public long getOrderId() { return orderId; }
    public BigDecimal getAmount() { return amount; }
    public String getStatus() { return status; }
}
