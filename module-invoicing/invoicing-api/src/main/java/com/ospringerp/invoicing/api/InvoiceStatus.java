package com.ospringerp.invoicing.api;

/** Life cycle of an invoice or bill. */
public enum InvoiceStatus {
    /** Created, not yet validated (no journal entry yet). */
    DRAFT,
    /** Validated: posted to Accounting, waiting for payment. */
    OPEN,
    PARTIALLY_PAID,
    PAID,
    CANCELLED
}
