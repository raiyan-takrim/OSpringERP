package com.ospringerp.sales.api;

/** Thrown when a requested customer id does not exist. */
public class CustomerNotFoundException extends RuntimeException {

    private final String customerId;

    public CustomerNotFoundException(String customerId) {
        super("Unknown customer: " + customerId);
        this.customerId = customerId;
    }

    public String customerId() {
        return customerId;
    }
}
