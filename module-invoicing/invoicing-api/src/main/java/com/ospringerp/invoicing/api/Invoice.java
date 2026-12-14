package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;

/**
 * A customer invoice or vendor bill.
 *
 * @param id               "INV-001" (customer invoice) or "BILL-001" (vendor bill)
 * @param sourceDocumentId the sales order ("SO-...") or purchase order ("PO-...") it was created from
 * @param partnerId        customer id ("C-...", owned by Sales) or vendor id ("V-...", owned by Procurement)
 * @param partnerName      copy of the partner's name when the invoice was created (invoices keep the name
 *                         they were issued with, so Invoicing never has to call Sales/Procurement back)
 * @param amount           total amount
 * @param amountPaid       paid so far (partial payments are an Invoicing use case)
 */
public record Invoice(String id, InvoiceType type, String sourceDocumentId, String partnerId, String partnerName,
                      LocalDate invoiceDate, LocalDate dueDate, InvoiceStatus status, Money amount, Money amountPaid) {

    /** What is still owed. */
    public Money amountDue() {
        return amount.minus(amountPaid);
    }

    /** True if money is still owed on it (not paid in full and not cancelled). */
    public boolean isOutstanding() {
        return status != InvoiceStatus.PAID && status != InvoiceStatus.CANCELLED;
    }
}
