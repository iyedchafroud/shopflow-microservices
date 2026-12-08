package com.shopflow.order.dto;

import jakarta.validation.constraints.*;

public record CreateOrderRequest(
        @NotBlank @Size(max = 100) String customerName,
        @NotNull @Positive Long productId,
        @NotNull @Min(1) @Max(100) Integer quantity,
        @NotBlank @Pattern(regexp = "\\d{16}", message = "must contain 16 digits") String cardNumber) {}
