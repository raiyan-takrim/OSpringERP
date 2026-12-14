package com.ospringerp.inventory.api;

/** Thrown when a reservation asks for more than the available quantity. */
public class InsufficientStockException extends RuntimeException {

    private final String productId;
    private final int requested;
    private final int available;

    public InsufficientStockException(String productId, int requested, int available) {
        super("Insufficient stock for " + productId + ": requested " + requested + ", available " + available);
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    public String productId() { return productId; }

    public int requested() { return requested; }

    public int available() { return available; }
}
