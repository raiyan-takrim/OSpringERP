package com.ospringerp.invoicing.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicePosting;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import java.util.List;

/** Console output for Invoicing, shared by Spring and OSGi. */
public final class InvoicingView {

    private InvoicingView() {
    }

    public static String list(List<Invoice> items) {
        return list("Invoices and bills", items);
    }

    /** Only customer invoices or only vendor bills. */
    public static String list(InvoiceType type, List<Invoice> items) {
        return list(type == InvoiceType.CUSTOMER_INVOICE ? "Customer invoices" : "Vendor bills", items);
    }

    /** All fields of one invoice or bill. */
    public static String detail(Invoice e) {
        boolean customer = e.type() == InvoiceType.CUSTOMER_INVOICE;
        return (customer ? "Customer invoice " : "Vendor bill ") + e.id() + " [" + e.status() + "]\n"
                + (customer ? "Customer:     " : "Vendor:       ") + e.partnerId() + " " + e.partnerName() + "\n"
                + "Source:       " + e.sourceDocumentId() + "\n"
                + "Invoice date: " + e.invoiceDate() + "   Due: " + e.dueDate() + "\n"
                + "Amount:       " + e.amount() + "\n"
                + "Paid:         " + e.amountPaid() + "\n"
                + "Amount due:   " + due(e) + "\n";
    }

    /** Validation result with its journal entry. */
    public static String validated(InvoicePosting posting) {
        Invoice e = posting.invoice();
        return "Validated " + e.id() + ". It is now " + e.status() + ".\n"
                + "Posted " + posting.journalEntryId() + " to Accounting: debit " + posting.debitAccount()
                + ", credit " + posting.creditAccount() + ", " + e.amount() + "\n"
                + detail(e);
    }

    /** Shows "-" when cancelled, so it does not look paid. */
    private static String due(Invoice e) {
        return e.status() == InvoiceStatus.CANCELLED ? "-" : e.amountDue().toString();
    }

    private static String list(String title, List<Invoice> items) {
        ConsoleTable table = new ConsoleTable("ID", "Type", "Source", "Partner", "Due Date", "Status", "Amount", "Due");
        for (Invoice e : items) {
            table.addRow(e.id(), e.type(), e.sourceDocumentId(), e.partnerId() + " " + e.partnerName(),
                    e.dueDate(), e.status(), e.amount(), due(e));
        }
        return title + "\n" + table.render();
    }
}
