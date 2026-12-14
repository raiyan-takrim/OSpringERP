package com.ospringerp.accounting.api;

import java.time.LocalDate;
import java.util.List;

/**
 * A posted journal entry. Total debits always equal total credits.
 * <p>
 * Part of the frozen Accounting contract.
 *
 * @param sourceDocumentId the invoice / bill / payment that caused it, e.g. "INV-001"
 */
public record JournalEntry(String id, LocalDate date, String sourceDocumentId, String description,
                           List<JournalLine> lines) {

    public JournalEntry {
        lines = List.copyOf(lines);
    }
}
