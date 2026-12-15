package com.ospringerp.invoicing.api;

import java.time.LocalDate;
import java.util.List;

/**
 * Aging of customer invoices (Accounts Receivable) or vendor bills (Accounts Payable).
 *
 * @param lines  one per partner, ordered by partner id
 * @param totals sum of all lines
 */
public record AgingReport(InvoiceType type, LocalDate asOf, List<AgingLine> lines, AgingLine totals) {

    public AgingReport {
        lines = List.copyOf(lines);
    }
}
