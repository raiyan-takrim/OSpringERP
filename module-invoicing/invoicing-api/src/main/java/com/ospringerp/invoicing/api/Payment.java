package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;

/**
 * A payment received for a customer invoice or made for a vendor bill.
 *
 * @param id             e.g. "PAY-001"
 * @param journalEntryId Accounting entry; null for seed data
 */
public record Payment(String id, String invoiceId, LocalDate date, Money amount, String journalEntryId) {
}
