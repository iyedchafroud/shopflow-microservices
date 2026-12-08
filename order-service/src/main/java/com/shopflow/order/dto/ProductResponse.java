package com.shopflow.order.dto;

import java.math.BigDecimal;

public record ProductResponse(Long id, String name, BigDecimal unitPrice, int stock) {}
