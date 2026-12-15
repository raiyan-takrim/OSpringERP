package com.ospringerp.invoicing.core.service;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicePosting;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.core.repository.InvoiceRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Invoicing business logic in plain Java (no Spring or OSGi). */
public class InvoicingServiceImpl implements InvoicingService {

    /** Default payment terms until UC4 is built. */
    static final int DEFAULT_PAYMENT_DAYS = 30;

    private final InvoiceRepository repository;
    private final AccountingService accountingService;
    private final Clock clock;
    private final IdGenerator invoiceIds;
    private final IdGenerator billIds;

    public InvoicingServiceImpl(InvoiceRepository repository, AccountingService accountingService) {
        this(repository, accountingService, Clock.systemDefaultZone());
    }

    /** For tests: a fixed clock makes "today" predictable. */
    public InvoicingServiceImpl(InvoiceRepository repository, AccountingService accountingService, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.accountingService = Objects.requireNonNull(accountingService, "accountingService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.invoiceIds = new IdGenerator("INV", count(InvoiceType.CUSTOMER_INVOICE));
        this.billIds = new IdGenerator("BILL", count(InvoiceType.VENDOR_BILL));
    }

    @Override
    public List<Invoice> listInvoices() {
        return repository.findAll();
    }

    @Override
    public List<Invoice> listInvoices(InvoiceType type) {
        return repository.findAll().stream().filter(i -> i.type() == type).toList();
    }

    @Override
    public Optional<Invoice> findInvoice(String invoiceId) {
        return repository.findById(invoiceId);
    }

    @Override
    public synchronized Invoice updateDraftInvoice(String invoiceId, Money amount, LocalDate invoiceDate) {
        Invoice invoice = requireInvoice(invoiceId);
        requireDraft(invoice, "edited");
        requirePositive(amount);
        if (invoiceDate == null) {
            throw new IllegalArgumentException("Invoice date is required");
        }
        if (invoiceDate.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Invoice date must not be in the future (was " + invoiceDate + ")");
        }
        long paymentDays = ChronoUnit.DAYS.between(invoice.invoiceDate(), invoice.dueDate());
        return repository.save(new Invoice(invoice.id(), invoice.type(), invoice.sourceDocumentId(),
                invoice.partnerId(), invoice.partnerName(), invoiceDate, invoiceDate.plusDays(paymentDays),
                invoice.status(), amount, invoice.amountPaid()));
    }

    @Override
    public synchronized Invoice cancelInvoice(String invoiceId) {
        Invoice invoice = requireInvoice(invoiceId);
        requireDraft(invoice, "cancelled");
        return repository.save(withStatus(invoice, InvoiceStatus.CANCELLED));
    }

    @Override
    public synchronized InvoicePosting validateInvoice(String invoiceId) {
        Invoice invoice = requireInvoice(invoiceId);
        requireDraft(invoice, "validated");
        boolean customer = invoice.type() == InvoiceType.CUSTOMER_INVOICE;
        String debit = customer ? StandardAccounts.ACCOUNTS_RECEIVABLE : StandardAccounts.PURCHASES;
        String credit = customer ? StandardAccounts.SALES_REVENUE : StandardAccounts.ACCOUNTS_PAYABLE;
        String description = (customer ? "Customer invoice " : "Vendor bill ") + invoice.id() + " validated: "
                + invoice.partnerName();
        // Post first, so the invoice stays DRAFT if Accounting refuses.
        JournalEntry entry = accountingService.postJournalEntry(invoice.id(), invoice.invoiceDate(), description,
                List.of(JournalLine.debit(debit, invoice.amount()), JournalLine.credit(credit, invoice.amount())));
        Invoice open = repository.save(withStatus(invoice, InvoiceStatus.OPEN));
        return new InvoicePosting(open, entry.id(), debit, credit);
    }

    @Override
    public Invoice createCustomerInvoice(String salesOrderId, String customerId, String customerName, Money amount) {
        return create(InvoiceType.CUSTOMER_INVOICE, invoiceIds, salesOrderId, customerId, customerName, amount);
    }

    @Override
    public Invoice createVendorBill(String purchaseOrderId, String vendorId, String vendorName, Money amount) {
        return create(InvoiceType.VENDOR_BILL, billIds, purchaseOrderId, vendorId, vendorName, amount);
    }

    @Override
    public Optional<Invoice> findInvoiceBySource(String sourceDocumentId) {
        return repository.findAll().stream()
                .filter(i -> i.sourceDocumentId().equals(sourceDocumentId))
                .filter(i -> i.status() != InvoiceStatus.CANCELLED)
                .findFirst();
    }

    @Override
    public Money outstandingAmount(String partnerId) {
        return repository.findAll().stream()
                .filter(i -> i.partnerId().equals(partnerId) && i.isOutstanding())
                .map(Invoice::amountDue)
                .reduce(Money.ZERO, Money::plus);
    }

    private synchronized Invoice create(InvoiceType type, IdGenerator ids, String sourceDocumentId,
                                        String partnerId, String partnerName, Money amount) {
        requirePositive(amount);
        requireText(sourceDocumentId, "Source document id");
        requireText(partnerId, "Partner id");
        requireText(partnerName, "Partner name");
        if (findInvoiceBySource(sourceDocumentId).isPresent()) {
            throw new IllegalArgumentException(sourceDocumentId + " already has an invoice");
        }
        LocalDate today = LocalDate.now(clock);
        Invoice invoice = new Invoice(ids.next(), type, sourceDocumentId, partnerId, partnerName, today,
                today.plusDays(DEFAULT_PAYMENT_DAYS), InvoiceStatus.DRAFT, amount, Money.ZERO);
        return repository.save(invoice);
    }

    private Invoice requireInvoice(String invoiceId) {
        return repository.findById(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown invoice: " + invoiceId));
    }

    private static Invoice withStatus(Invoice invoice, InvoiceStatus status) {
        return new Invoice(invoice.id(), invoice.type(), invoice.sourceDocumentId(), invoice.partnerId(),
                invoice.partnerName(), invoice.invoiceDate(), invoice.dueDate(), status, invoice.amount(),
                invoice.amountPaid());
    }

    private static void requireDraft(Invoice invoice, String action) {
        if (invoice.status() != InvoiceStatus.DRAFT) {
            throw new IllegalStateException(invoice.id() + " is " + invoice.status()
                    + ": only DRAFT invoices can be " + action);
        }
    }

    private static void requirePositive(Money amount) {
        if (amount == null || amount.compareTo(Money.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive (was " + amount + ")");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private int count(InvoiceType type) {
        return (int) repository.findAll().stream().filter(i -> i.type() == type).count();
    }
}
