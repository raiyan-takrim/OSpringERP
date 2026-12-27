package com.ospringerp.invoicing.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.AgingLine;
import com.ospringerp.invoicing.api.AgingReport;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicePosting;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.Payment;
import com.ospringerp.invoicing.api.PaymentResult;
import com.ospringerp.invoicing.api.PaymentTerm;
import com.ospringerp.invoicing.api.Reminder;
import java.time.temporal.ChronoUnit;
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
                + "Terms:        " + term(e) + "\n"
                + "Amount:       " + e.amount() + "\n"
                + "Paid:         " + e.amountPaid() + "\n"
                + "Amount due:   " + due(e) + "\n";
    }

    /** One invoice or bill, with its payments if it has any. */
    public static String detail(Invoice e, List<Payment> payments) {
        return detail(e) + (payments.isEmpty() ? "" : payments(payments));
    }

    public static String created(Invoice e) {
        return "Created " + e.id() + " (DRAFT).\n" + detail(e);
    }

    public static String updated(Invoice e) {
        return "Updated " + e.id() + ".\n" + detail(e);
    }

    public static String termsSet(Invoice e) {
        return "Updated " + e.id() + ". It is now due on " + e.dueDate() + ".\n" + detail(e);
    }

    public static String cancelled(Invoice e) {
        return "Cancelled " + e.id() + ".\n";
    }

    public static String error(String message) {
        return "ERROR: " + message + "\n";
    }

    /** Validation result with its journal entry. */
    public static String validated(InvoicePosting posting) {
        Invoice e = posting.invoice();
        return "Validated " + e.id() + ". It is now " + e.status() + ".\n"
                + posted(posting, e.amount())
                + detail(e);
    }

    /** Payment result with its journal entry. */
    public static String paid(PaymentResult result) {
        Payment p = result.payment();
        Invoice e = result.posting().invoice();
        return "Registered " + p.id() + " for " + e.id() + ": " + p.amount() + " on " + p.date()
                + ". It is now " + e.status() + ".\n"
                + posted(result.posting(), p.amount())
                + detail(e);
    }

    public static String payments(List<Payment> items) {
        ConsoleTable table = new ConsoleTable("ID", "Invoice", "Date", "Amount", "Journal Entry");
        for (Payment p : items) {
            table.addRow(p.id(), p.invoiceId(), p.date(), p.amount(),
                    p.journalEntryId() == null ? "-" : p.journalEntryId());
        }
        return "Payments\n" + table.render();
    }

    private static String posted(InvoicePosting posting, Money amount) {
        return "Posted " + posting.journalEntryId() + " to Accounting: debit " + posting.debitAccount()
                + ", credit " + posting.creditAccount() + ", " + amount + "\n";
    }

    public static String overdue(List<Invoice> items) {
        return items.isEmpty() ? "No overdue customer invoices.\n" : list("Overdue customer invoices", items);
    }

    /** The message of each new reminder. */
    public static String sentReminders(List<Reminder> items) {
        if (items.isEmpty()) {
            return "No reminders to send: nothing is overdue, or reminders were already sent today.\n";
        }
        StringBuilder sb = new StringBuilder("Sent " + items.size() + " reminder(s).\n");
        for (Reminder r : items) {
            sb.append("\n[").append(r.id()).append("] To: ").append(r.customerId()).append(' ')
                    .append(r.customerName()).append('\n')
                    .append("Invoice ").append(r.invoiceId()).append(" was due on ").append(r.dueDate())
                    .append(" and is ").append(r.daysOverdue()).append(" day(s) overdue.\n")
                    .append("Please pay ").append(r.amountDue()).append(" as soon as possible.\n");
        }
        return sb.toString();
    }

    public static String reminders(List<Reminder> items) {
        ConsoleTable table = new ConsoleTable("ID", "Invoice", "Customer", "Sent", "Days Overdue", "Amount Due");
        for (Reminder r : items) {
            table.addRow(r.id(), r.invoiceId(), r.customerId() + " " + r.customerName(), r.sentDate(),
                    r.daysOverdue(), r.amountDue());
        }
        return "Reminders\n" + table.render();
    }

    /** The AR report, then the AP report. */
    public static String aging(AgingReport receivable, AgingReport payable) {
        return aging(receivable) + "\n" + aging(payable);
    }

    public static String aging(AgingReport report) {
        boolean customer = report.type() == InvoiceType.CUSTOMER_INVOICE;
        String title = (customer ? "Accounts Receivable" : "Accounts Payable") + " aging as of " + report.asOf() + "\n";
        if (report.lines().isEmpty()) {
            return title + "Nothing outstanding.\n";
        }
        ConsoleTable table = new ConsoleTable(customer ? "Customer" : "Vendor", "Not Due", "1-30 Days", "31-60 Days",
                "61-90 Days", "Over 90 Days", "Total");
        report.lines().forEach(line -> addAging(table, line));
        addAging(table, report.totals());
        return title + table.render();
    }

    private static void addAging(ConsoleTable table, AgingLine e) {
        table.addRow((e.partnerId() + " " + e.partnerName()).trim(), e.current(), e.days1To30(), e.days31To60(),
                e.days61To90(), e.over90(), e.total());
    }

    /** Numbered payment terms to choose from. */
    public static String paymentTerms() {
        StringBuilder sb = new StringBuilder("Payment terms\n");
        for (PaymentTerm term : PaymentTerm.values()) {
            sb.append(term.ordinal() + 1).append(". ").append(term.label()).append('\n');
        }
        return sb.toString();
    }

    /** Payment terms, worked out from the invoice and due dates. */
    private static String term(Invoice e) {
        long days = ChronoUnit.DAYS.between(e.invoiceDate(), e.dueDate());
        for (PaymentTerm term : PaymentTerm.values()) {
            if (term.days() == days) {
                return term.label();
            }
        }
        return days + " days";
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
