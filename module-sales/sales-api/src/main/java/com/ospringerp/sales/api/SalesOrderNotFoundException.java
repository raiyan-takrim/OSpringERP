package com.ospringerp.sales.api;

/** Thrown when a requested sales order id does not exist. */
public class SalesOrderNotFoundException extends RuntimeException {

    private final String orderId;

    public SalesOrderNotFoundException(String orderId) {
        super("Unknown sales order: " + orderId);
        this.orderId = orderId;
    }

    public String orderId() {
        return orderId;
    }
}
