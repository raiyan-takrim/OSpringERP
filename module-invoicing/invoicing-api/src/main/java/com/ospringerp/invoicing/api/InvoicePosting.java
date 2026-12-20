package com.ospringerp.invoicing.api;

/** An invoice or bill and the journal entry posted for it. */
public record InvoicePosting(Invoice invoice, String journalEntryId, String debitAccount, String creditAccount) {
}
