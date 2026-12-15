package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Invoicing &amp; Payments - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Kristern Lim Yu Xi. Use cases (descriptions: docs/uml/invoicing-use-cases.md,
 * test cases: docs/testing/invoicing-test-cases.md):
 * <ul>
 *   <li>UC-IVC-01 Manage customer invoices and vendor bills (list, view, create, edit, cancel)</li>
 *   <li>TODO UC-IVC-02 Validate invoice from draft to open (then post to Accounting with postJournalEntry)</li>
 *   <li>TODO UC-IVC-03 Register full or partial payments (post to Accounting)</li>
 *   <li>TODO UC-IVC-04 Calculate due dates from payment terms (replace the default "net 30 days")</li>
 *   <li>TODO UC-IVC-05 Send overdue invoice reminders</li>
 *   <li>TODO UC-IVC-06 Generate AR/AP aging report</li>
 * </ul>
 * Uses: Accounting (API only).
 */
public interface InvoicingService {

    // ---------- UC1 Manage customer invoices and vendor bills ----------

    /** Lists all invoices and bills, ordered by id. */
    List<Invoice> listInvoices();

    /** Lists only customer invoices or only vendor bills, ordered by id. */
    List<Invoice> listInvoices(InvoiceType type);

    /** One invoice or bill; empty if the id is unknown. */
    Optional<Invoice> findInvoice(String invoiceId);

    /**
     * Edits a DRAFT invoice or bill. The due date moves with the invoice date, so the number of days
     * the partner has to pay stays the same.
     *
     * @throws IllegalArgumentException unknown invoice, amount not positive, or invoice date missing or in the future
     * @throws IllegalStateException    the invoice is not DRAFT
     */
    Invoice updateDraftInvoice(String invoiceId, Money amount, LocalDate invoiceDate);

    /**
     * Cancels a DRAFT invoice or bill. It is kept for history and no longer counts as outstanding, and its
     * sales/purchase order can be invoiced again. Invoices are never deleted, so ids are never reused.
     *
     * @throws IllegalArgumentException unknown invoice
     * @throws IllegalStateException    the invoice is not DRAFT
     */
    Invoice cancelInvoice(String invoiceId);

    // ---------- Contract methods used by other modules ----------

    /**
     * Contract (Sales: "Invoice sales order"). Creates a {@link InvoiceStatus#DRAFT} customer invoice
     * dated today; the due date comes from payment terms (default: 30 days).
     *
     * @param salesOrderId source document, e.g. "SO-002"
     * @param customerId   e.g. "C-002" (Customer is owned by Sales)
     * @param customerName copy of the customer's name, passed by Sales so Invoicing never calls Sales back
     * @param amount       total to invoice
     * @return the new invoice ("INV-...")
     * @throws IllegalArgumentException if amount is not positive, or the sales order already has an invoice
     */
    Invoice createCustomerInvoice(String salesOrderId, String customerId, String customerName, Money amount);

    /**
     * Contract (Procurement: "Create vendor bill from purchase order"). Same rules as
     * {@link #createCustomerInvoice}, for a vendor.
     *
     * @return the new vendor bill ("BILL-...")
     * @throws IllegalArgumentException if amount is not positive, or the purchase order already has a bill
     */
    Invoice createVendorBill(String purchaseOrderId, String vendorId, String vendorName, Money amount);

    /**
     * Contract (Sales, Procurement: "is this order already invoiced?").
     *
     * @return the non-cancelled invoice/bill created from that sales or purchase order, if any
     */
    Optional<Invoice> findInvoiceBySource(String sourceDocumentId);

    /**
     * Contract (Sales: "Check customer credit limit on confirmation").
     *
     * @return the total still owed by (customer) or to (vendor) this partner across all outstanding
     *         invoices/bills; {@code RM 0.00} if none
     */
    Money outstandingAmount(String partnerId);
}
