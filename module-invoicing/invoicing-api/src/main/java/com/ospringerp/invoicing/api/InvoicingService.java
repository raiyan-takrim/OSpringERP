package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Invoicing &amp; Payments service. Owner: Kristern Lim Yu Xi.
 * <p>
 * Methods marked "Contract" are used by other modules: do not change them (see docs/api-contracts.md).
 * <ul>
 *   <li>UC1 Manage customer invoices and vendor bills</li>
 *   <li>UC2 Validate invoice from draft to open</li>
 *   <li>UC3 Register full or partial payments</li>
 *   <li>UC4 Calculate due dates from payment terms</li>
 *   <li>UC5 Send overdue invoice reminders</li>
 *   <li>UC6 Generate AR/AP aging report</li>
 * </ul>
 */
public interface InvoicingService {

    // ---------- UC1 Manage customer invoices and vendor bills ----------

    /** All invoices and bills, ordered by id. */
    List<Invoice> listInvoices();

    /** Only customer invoices or only vendor bills, ordered by id. */
    List<Invoice> listInvoices(InvoiceType type);

    /** One invoice or bill; empty if unknown. */
    Optional<Invoice> findInvoice(String invoiceId);

    /**
     * Edits a DRAFT. The due date moves with the invoice date.
     *
     * @throws IllegalArgumentException unknown id, amount not positive, or date missing or in the future
     * @throws IllegalStateException    not DRAFT
     */
    Invoice updateDraftInvoice(String invoiceId, Money amount, LocalDate invoiceDate);

    /**
     * Cancels a DRAFT. The record is kept, and its order can be invoiced again.
     *
     * @throws IllegalArgumentException unknown id
     * @throws IllegalStateException    not DRAFT
     */
    Invoice cancelInvoice(String invoiceId);

    // ---------- UC2 Validate invoice from draft to open ----------

    /**
     * Posts a DRAFT to Accounting and makes it OPEN.
     *
     * @throws IllegalArgumentException unknown id, or Accounting refuses the entry
     * @throws IllegalStateException    not DRAFT
     */
    InvoicePosting validateInvoice(String invoiceId);

    // ---------- UC3 Register full or partial payments ----------

    /**
     * Registers a payment and posts it to Accounting. The invoice becomes PAID, or PARTIALLY_PAID if money is still due.
     *
     * @throws IllegalArgumentException unknown id, amount not positive or more than due, date missing, in the future
     *                                  or before the invoice date, or Accounting refuses the entry
     * @throws IllegalStateException    not OPEN or PARTIALLY_PAID
     */
    PaymentResult registerPayment(String invoiceId, Money amount, LocalDate date);

    /** All payments, ordered by id. */
    List<Payment> listPayments();

    /** Payments of one invoice or bill, ordered by id; empty if none. */
    List<Payment> listPayments(String invoiceId);

    // ---------- UC4 Calculate due dates from payment terms ----------

    /**
     * Sets the payment terms of a DRAFT and recalculates its due date. New invoices start at {@link PaymentTerm#NET_30}.
     *
     * @throws IllegalArgumentException unknown id, or term missing
     * @throws IllegalStateException    not DRAFT
     */
    Invoice setPaymentTerm(String invoiceId, PaymentTerm term);

    // ---------- UC5 Send overdue invoice reminders ----------

    /** Validated customer invoices with money due after their due date, longest overdue first. */
    List<Invoice> listOverdueInvoices();

    /**
     * Records a reminder for every overdue customer invoice, at most one per invoice per day.
     *
     * @return the new reminders; empty if there was nothing to send
     */
    List<Reminder> sendOverdueReminders();

    /** All sent reminders, ordered by id. */
    List<Reminder> listReminders();

    // ---------- UC6 Generate AR/AP aging report ----------

    /** Validated, unpaid invoices (AR) or bills (AP) as of today, per partner and days overdue. */
    AgingReport agingReport(InvoiceType type);

    // ---------- Contract methods used by other modules ----------

    /**
     * Contract (Sales). Creates a DRAFT customer invoice dated today, due by {@link PaymentTerm#NET_30}.
     *
     * @throws IllegalArgumentException a value is missing, amount not positive, or order already invoiced
     */
    Invoice createCustomerInvoice(String salesOrderId, String customerId, String customerName, Money amount);

    /**
     * Contract (Procurement). Creates a DRAFT vendor bill; same rules as {@link #createCustomerInvoice}.
     *
     * @throws IllegalArgumentException a value is missing, amount not positive, or order already billed
     */
    Invoice createVendorBill(String purchaseOrderId, String vendorId, String vendorName, Money amount);

    /** Contract (Sales, Procurement). The non-cancelled invoice or bill of an order, if any. */
    Optional<Invoice> findInvoiceBySource(String sourceDocumentId);

    /** Contract (Sales). Total unpaid amount of a partner; RM 0.00 if none. */
    Money outstandingAmount(String partnerId);
}
