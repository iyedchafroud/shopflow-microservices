package com.shopflow.order.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String customerName;
    private Long productId;
    private int quantity;
    @Column(precision = 12, scale = 2) private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING) private OrderStatus status;
    private String paymentId;
    private Instant createdAt;

    @PrePersist void onCreate() { createdAt = Instant.now(); }

    public Long getId() { return id; }                         public void setId(Long id) { this.id = id; }
    public String getCustomerName() { return customerName; }   public void setCustomerName(String v) { customerName = v; }
    public Long getProductId() { return productId; }           public void setProductId(Long v) { productId = v; }
    public int getQuantity() { return quantity; }              public void setQuantity(int v) { quantity = v; }
    public BigDecimal getTotalAmount() { return totalAmount; } public void setTotalAmount(BigDecimal v) { totalAmount = v; }
    public OrderStatus getStatus() { return status; }          public void setStatus(OrderStatus v) { status = v; }
    public String getPaymentId() { return paymentId; }         public void setPaymentId(String v) { paymentId = v; }
    public Instant getCreatedAt() { return createdAt; }
}
