package com.shopflow.order.client;

public record ReservedItem(long productId, String name, long unitPriceCents, int remainingStock) {}
