package com.ospringerp.invoicing.api;

import com.ospringerp.common.Money;
import java.util.List;
import java.util.Optional;

/**
 * Invoicing &amp; Payments - public service contract.
 * <p>
 * <b>FROZEN API</b> (see docs/api-contracts.md): methods marked "Contract" are used by other modules
 * and must not change without their agreement. The owner may ADD new methods freely.
 * <p>
 * Owner: Kristern Lim Yu Xi. Planned use cases (TODO):
 * <ul>
 *   <li>Manage customer invoices and vendor bills (CRUD)</li>
 *   <li>Validate invoice from draft to open (then post to Accounting with postJournalEntry)</li>
 *   <li>Register full or partial payments (post to Accounting)</li>
 *   <li>Calculate due dates from payment terms (replace the default "net 30 days")</li>
 *   <li>Send overdue invoice reminders</li>
 *   <li>Generate AR/AP aging report</li>
 * </ul>
 * Uses: Accounting (API only).
 */
public interface InvoicingService {

    /** UC: list all invoices and bills, ordered by id (PLACEHOLDER - owner replaces). */
    List<Invoice> listInvoices();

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
