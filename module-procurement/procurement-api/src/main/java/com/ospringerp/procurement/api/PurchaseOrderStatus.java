package com.ospringerp.procurement.api;

/**
 * Lifecycle of a purchase order:
 * {@code DRAFT -> CONFIRMED -> PARTIALLY_RECEIVED -> RECEIVED -> BILLED}, or {@code CANCELLED}.
 */
public enum PurchaseOrderStatus {
    /** Being prepared: lines can still be edited, or the PO deleted. */
    DRAFT,
    /** Sent to the vendor; waiting for goods. */
    CONFIRMED,
    /** Some, but not all, goods received. */
    PARTIALLY_RECEIVED,
    /** All goods received; ready to be billed. */
    RECEIVED,
    /** Vendor bill created in Invoicing. */
    BILLED,
    /** Cancelled before any goods were received. */
    CANCELLED;

    /** Still expecting goods (DRAFT, CONFIRMED or PARTIALLY_RECEIVED). */
    public boolean isOpen() {
        return this == DRAFT || this == CONFIRMED || this == PARTIALLY_RECEIVED;
    }
}
