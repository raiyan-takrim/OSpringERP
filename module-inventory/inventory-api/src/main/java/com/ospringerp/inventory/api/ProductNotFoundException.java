package com.ospringerp.inventory.api;

/** Thrown when a product id does not exist. */
public class ProductNotFoundException extends RuntimeException {

    private final String productId;

    public ProductNotFoundException(String productId) {
        super("Unknown product: " + productId);
        this.productId = productId;
    }

    public String productId() {
        return productId;
    }
}
