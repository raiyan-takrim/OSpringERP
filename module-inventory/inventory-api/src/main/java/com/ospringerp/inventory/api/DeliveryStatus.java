package com.ospringerp.inventory.api;

/** Life cycle of a delivery order. */
public enum DeliveryStatus {
    /** Some quantity is on back order. */
    WAITING,
    /** Everything is reserved and can be shipped. */
    READY,
    /** Part was shipped, the rest is on back order. */
    PARTIALLY_DELIVERED,
    DELIVERED,
    CANCELLED
}
