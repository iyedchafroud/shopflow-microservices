package com.shopflow.order.client;

/** status : APPROVED | DECLINED | PENDING (fallback when the payment service is unavailable). */
public record PaymentResult(String paymentId, String status) {}
