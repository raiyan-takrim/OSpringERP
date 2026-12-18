package com.ospringerp.invoicing.api;

/** A registered payment, with the updated invoice and its journal entry. */
public record PaymentResult(Payment payment, InvoicePosting posting) {
}
