package com.ospringerp.sales.api;

/** Result of {@link SalesService#canFulfil(String, int)}. */
public record FulfilmentCheck(String productId, String productName, int requested, int available) {

    public boolean canFulfil() {
        return available >= requested;
    }

    public int shortBy() {
        return Math.max(0, requested - available);
    }
}
