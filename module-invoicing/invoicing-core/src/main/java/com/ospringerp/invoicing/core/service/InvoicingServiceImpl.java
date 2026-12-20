package com.ospringerp.invoicing.core.service;

import com.ospringerp.accounting.api.AccountingService;
import com.ospringerp.accounting.api.JournalEntry;
import com.ospringerp.accounting.api.JournalLine;
import com.ospringerp.accounting.api.StandardAccounts;
import com.ospringerp.common.IdGenerator;
import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.AgingLine;
import com.ospringerp.invoicing.api.AgingReport;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoicePosting;
import com.ospringerp.invoicing.api.InvoiceStatus;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.api.Payment;
import com.ospringerp.invoicing.api.PaymentResult;
import com.ospringerp.invoicing.api.PaymentTerm;
import com.ospringerp.invoicing.api.Reminder;
import com.ospringerp.invoicing.core.repository.InvoiceRepository;
import com.ospringerp.invoicing.core.repository.PaymentRepository;
import com.ospringerp.invoicing.core.repository.ReminderRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/** Invoicing business logic in plain Java (no Spring or OSGi). */
public class InvoicingServiceImpl implements InvoicingService {

    private static final PaymentTerm DEFAULT_TERM = PaymentTerm.NET_30;

    private final InvoiceRepository repository;
    private final PaymentRepository payments;
    private final ReminderRepository reminders;
    private final AccountingService accountingService;
    private final Clock clock;
    private final IdGenerator invoiceIds;
    private final IdGenerator billIds;

    public InvoicingServiceImpl(InvoiceRepository repository, PaymentRepository payments,
                                ReminderRepository reminders, AccountingService accountingService) {
        this(repository, payments, reminders, accountingService, Clock.systemDefaultZone());
    }

    /** For tests: a fixed clock makes "today" predictable. */
    public InvoicingServiceImpl(InvoiceRepository repository, PaymentRepository payments,
                                ReminderRepository reminders, AccountingService accountingService, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.payments = Objects.requireNonNull(payments, "payments");
        this.reminders = Objects.requireNonNull(reminders, "reminders");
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
        requireNotFuture(invoiceDate, "Invoice date");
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
    public synchronized PaymentResult registerPayment(String invoiceId, Money amount, LocalDate date) {
        Invoice invoice = requireInvoice(invoiceId);
        if (!isPayable(invoice)) {
            throw new IllegalStateException(invoice.id() + " is " + invoice.status()
                    + ": only OPEN or PARTIALLY_PAID invoices can be paid");
        }
        requirePositive(amount);
        if (amount.compareTo(invoice.amountDue()) > 0) {
            throw new IllegalArgumentException("Payment " + amount + " is more than the amount due "
                    + invoice.amountDue());
        }
        requireNotFuture(date, "Payment date");
        if (date.isBefore(invoice.invoiceDate())) {
            throw new IllegalArgumentException("Payment date must not be before the invoice date "
                    + invoice.invoiceDate());
        }

        boolean customer = invoice.type() == InvoiceType.CUSTOMER_INVOICE;
        String debit = customer ? StandardAccounts.CASH_AT_BANK : StandardAccounts.ACCOUNTS_PAYABLE;
        String credit = customer ? StandardAccounts.ACCOUNTS_RECEIVABLE : StandardAccounts.CASH_AT_BANK;
        String paymentId = new IdGenerator("PAY", payments.findAll().size()).next();
        String description = "Payment for " + invoice.id() + ": " + invoice.partnerName();
        // Post first, so nothing is saved if Accounting refuses.
        JournalEntry entry = accountingService.postJournalEntry(paymentId, date, description,
                List.of(JournalLine.debit(debit, amount), JournalLine.credit(credit, amount)));

        Money paid = invoice.amountPaid().plus(amount);
        InvoiceStatus status = paid.equals(invoice.amount()) ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;
        Invoice updated = repository.save(new Invoice(invoice.id(), invoice.type(), invoice.sourceDocumentId(),
                invoice.partnerId(), invoice.partnerName(), invoice.invoiceDate(), invoice.dueDate(), status,
                invoice.amount(), paid));
        Payment payment = payments.save(new Payment(paymentId, invoice.id(), date, amount, entry.id()));
        return new PaymentResult(payment, new InvoicePosting(updated, entry.id(), debit, credit));
    }

    @Override
    public List<Payment> listPayments() {
        return payments.findAll();
    }

    @Override
    public List<Payment> listPayments(String invoiceId) {
        return payments.findAll().stream().filter(p -> p.invoiceId().equals(invoiceId)).toList();
    }

    @Override
    public synchronized Invoice setPaymentTerm(String invoiceId, PaymentTerm term) {
        Invoice invoice = requireInvoice(invoiceId);
        requireDraft(invoice, "given new payment terms");
        if (term == null) {
            throw new IllegalArgumentException("Payment term is required");
        }
        return repository.save(new Invoice(invoice.id(), invoice.type(), invoice.sourceDocumentId(),
                invoice.partnerId(), invoice.partnerName(), invoice.invoiceDate(),
                invoice.invoiceDate().plusDays(term.days()), invoice.status(), invoice.amount(),
                invoice.amountPaid()));
    }

    @Override
    public List<Invoice> listOverdueInvoices() {
        LocalDate today = LocalDate.now(clock);
        return repository.findAll().stream()
                .filter(i -> i.type() == InvoiceType.CUSTOMER_INVOICE)
                .filter(InvoicingServiceImpl::isPayable)
                .filter(i -> i.dueDate().isBefore(today))
                .sorted(Comparator.comparing(Invoice::dueDate))
                .toList();
    }

    @Override
    public synchronized List<Reminder> sendOverdueReminders() {
        LocalDate today = LocalDate.now(clock);
        List<Reminder> sent = new ArrayList<>();
        for (Invoice invoice : listOverdueInvoices()) {
            boolean sentToday = reminders.findAll().stream()
                    .anyMatch(r -> r.invoiceId().equals(invoice.id()) && r.sentDate().equals(today));
            if (!sentToday) {
                String id = new IdGenerator("REM", reminders.findAll().size()).next();
                sent.add(reminders.save(new Reminder(id, invoice.id(), invoice.partnerId(), invoice.partnerName(),
                        today, invoice.dueDate(), ChronoUnit.DAYS.between(invoice.dueDate(), today),
                        invoice.amountDue())));
            }
        }
        return sent;
    }

    @Override
    public List<Reminder> listReminders() {
        return reminders.findAll();
    }

    @Override
    public AgingReport agingReport(InvoiceType type) {
        LocalDate today = LocalDate.now(clock);
        Map<String, String> names = new TreeMap<>();
        Map<String, Money[]> amounts = new TreeMap<>();
        Money[] totals = emptyBuckets();
        for (Invoice invoice : listInvoices(type)) {
            if (isPayable(invoice)) {
                int bucket = agingBucket(ChronoUnit.DAYS.between(invoice.dueDate(), today));
                names.put(invoice.partnerId(), invoice.partnerName());
                Money[] partner = amounts.computeIfAbsent(invoice.partnerId(), id -> emptyBuckets());
                partner[bucket] = partner[bucket].plus(invoice.amountDue());
                totals[bucket] = totals[bucket].plus(invoice.amountDue());
            }
        }
        List<AgingLine> lines = amounts.entrySet().stream()
                .map(e -> agingLine(e.getKey(), names.get(e.getKey()), e.getValue()))
                .toList();
        return new AgingReport(type, today, lines, agingLine("", "TOTAL", totals));
    }

    /** 0 = not overdue, 1 = 1-30 days, 2 = 31-60, 3 = 61-90, 4 = over 90. */
    private static int agingBucket(long daysOverdue) {
        if (daysOverdue <= 0) {
            return 0;
        }
        return (int) Math.min(4, (daysOverdue - 1) / 30 + 1);
    }

    private static Money[] emptyBuckets() {
        Money[] buckets = new Money[5];
        Arrays.fill(buckets, Money.ZERO);
        return buckets;
    }

    private static AgingLine agingLine(String partnerId, String partnerName, Money[] b) {
        return new AgingLine(partnerId, partnerName, b[0], b[1], b[2], b[3], b[4]);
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
                today.plusDays(DEFAULT_TERM.days()), InvoiceStatus.DRAFT, amount, Money.ZERO);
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

    /** Validated and not fully paid. */
    private static boolean isPayable(Invoice invoice) {
        return invoice.status() == InvoiceStatus.OPEN || invoice.status() == InvoiceStatus.PARTIALLY_PAID;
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

    private void requireNotFuture(LocalDate date, String field) {
        if (date == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (date.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException(field + " must not be in the future (was " + date + ")");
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
