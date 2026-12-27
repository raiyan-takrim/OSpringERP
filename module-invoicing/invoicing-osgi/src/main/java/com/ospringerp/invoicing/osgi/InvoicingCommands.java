package com.ospringerp.invoicing.osgi;

import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.view.InvoicingInput;
import com.ospringerp.invoicing.core.view.InvoicingView;
import java.time.LocalDate;
import java.util.function.Supplier;

/** Gogo commands, scope {@code invoicing}. Quote values with spaces. Same output as the Spring menu. */
public class InvoicingCommands {

    /** Command names registered by the activator. */
    static final String[] FUNCTIONS = {
            "list", "invoices", "bills", "view", "newinvoice", "newbill", "edit", "cancel",
            "validate", "pay", "payments", "terms",
            "overdue", "remind", "reminders", "aging"};

    private final InvoicingService service;

    public InvoicingCommands(InvoicingService service) {
        this.service = service;
    }

    // ---------- UC1 Manage customer invoices and vendor bills ----------

    /** {@code invoicing:list} */
    public void list() {
        show(() -> InvoicingView.list(service.listInvoices()));
    }

    /** {@code invoicing:invoices} customer invoices only. */
    public void invoices() {
        show(() -> InvoicingView.list(InvoiceType.CUSTOMER_INVOICE,
                service.listInvoices(InvoiceType.CUSTOMER_INVOICE)));
    }

    /** {@code invoicing:bills} vendor bills only. */
    public void bills() {
        show(() -> InvoicingView.list(InvoiceType.VENDOR_BILL, service.listInvoices(InvoiceType.VENDOR_BILL)));
    }

    /** {@code invoicing:view INV-001} */
    public void view(String id) {
        show(() -> InvoicingView.detail(find(id), service.listPayments(id)));
    }

    /** {@code invoicing:newinvoice SO-003 C-001 "Customer name" 1250.00} */
    public void newinvoice(String salesOrderId, String customerId, String customerName, String amount) {
        show(() -> InvoicingView.created(service.createCustomerInvoice(salesOrderId, customerId, customerName,
                InvoicingInput.amount(amount))));
    }

    /** {@code invoicing:newbill PO-003 V-001 "Vendor name" 1250.00} */
    public void newbill(String purchaseOrderId, String vendorId, String vendorName, String amount) {
        show(() -> InvoicingView.created(service.createVendorBill(purchaseOrderId, vendorId, vendorName,
                InvoicingInput.amount(amount))));
    }

    /** {@code invoicing:edit INV-001 1300.00} changes the amount only. */
    public void edit(String id, String amount) {
        edit(id, amount, "");
    }

    /** {@code invoicing:edit INV-001 "" 2026-12-01}; "" keeps the current value. */
    public void edit(String id, String amount, String invoiceDate) {
        show(() -> {
            Invoice current = find(id);
            return InvoicingView.updated(service.updateDraftInvoice(id,
                    InvoicingInput.amount(amount, current.amount()),
                    InvoicingInput.date(invoiceDate, current.invoiceDate())));
        });
    }

    /** {@code invoicing:cancel INV-001} */
    public void cancel(String id) {
        show(() -> InvoicingView.cancelled(service.cancelInvoice(id)));
    }

    // ---------- UC2 Validate invoice from draft to open ----------

    /** {@code invoicing:validate INV-003} posts it to Accounting. */
    public void validate(String id) {
        show(() -> InvoicingView.validated(service.validateInvoice(id)));
    }

    // ---------- UC3 Register full or partial payments ----------

    /** {@code invoicing:pay INV-001} pays in full, today. */
    public void pay(String id) {
        pay(id, "", "");
    }

    /** {@code invoicing:pay INV-001 2000.00} pays part of it, today. */
    public void pay(String id, String amount) {
        pay(id, amount, "");
    }

    /** {@code invoicing:pay INV-001 2000.00 2026-12-20}; "" as amount pays in full. */
    public void pay(String id, String amount, String date) {
        show(() -> InvoicingView.paid(service.registerPayment(id,
                InvoicingInput.amount(amount, find(id).amountDue()),
                InvoicingInput.date(date, LocalDate.now()))));
    }

    /** {@code invoicing:payments} */
    public void payments() {
        show(() -> InvoicingView.payments(service.listPayments()));
    }

    // ---------- UC4 Calculate due dates from payment terms ----------

    /** {@code invoicing:terms} the numbered terms to choose from. */
    public void terms() {
        show(InvoicingView::paymentTerms);
    }

    /** {@code invoicing:terms INV-003 2} sets the terms and recalculates the due date. */
    public void terms(String id, String number) {
        show(() -> InvoicingView.termsSet(service.setPaymentTerm(id, InvoicingInput.paymentTerm(number))));
    }

    // ---------- UC5 Send overdue invoice reminders ----------

    /** {@code invoicing:overdue} */
    public void overdue() {
        show(() -> InvoicingView.overdue(service.listOverdueInvoices()));
    }

    /** {@code invoicing:remind} sends a reminder for every overdue invoice, at most one per day. */
    public void remind() {
        show(() -> InvoicingView.sentReminders(service.sendOverdueReminders()));
    }

    /** {@code invoicing:reminders} all sent reminders. */
    public void reminders() {
        show(() -> InvoicingView.reminders(service.listReminders()));
    }

    // ---------- UC6 Generate AR/AP aging report ----------

    /** {@code invoicing:aging} */
    public void aging() {
        show(() -> InvoicingView.aging(service.agingReport(InvoiceType.CUSTOMER_INVOICE),
                service.agingReport(InvoiceType.VENDOR_BILL)));
    }

    private Invoice find(String id) {
        return service.findInvoice(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown invoice: " + id));
    }

    private static void show(Supplier<String> action) {
        try {
            System.out.print(action.get());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.print(InvoicingView.error(e.getMessage()));
        }
    }
}
