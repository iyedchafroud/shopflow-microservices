package com.shopflow.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOrderRequest(@NotBlank @Size(max = 100) String customerName) {}
