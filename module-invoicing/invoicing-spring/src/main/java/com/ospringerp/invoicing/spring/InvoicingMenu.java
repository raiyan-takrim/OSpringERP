package com.ospringerp.invoicing.spring;

import com.ospringerp.common.Money;
import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.invoicing.api.InvoiceType;
import com.ospringerp.invoicing.api.InvoicingService;
import com.ospringerp.invoicing.api.PaymentTerm;
import com.ospringerp.invoicing.core.view.InvoicingInput;
import com.ospringerp.invoicing.core.view.InvoicingView;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Invoicing console menu. Business rules are in InvoicingService. */
@Component
public class InvoicingMenu implements ModuleMenu {

    private final InvoicingService service;

    public InvoicingMenu(InvoicingService service) {
        this.service = service;
    }

    @Override
    public int order() {
        return 4;
    }

    @Override
    public String title() {
        return "Invoicing & Payments";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("1. List all invoices and bills");
            out.println("2. List customer invoices");
            out.println("3. List vendor bills");
            out.println("4. View invoice or bill");
            out.println("5. Create customer invoice");
            out.println("6. Create vendor bill");
            out.println("7. Edit draft invoice or bill");
            out.println("8. Cancel draft invoice or bill");
            out.println("9. Validate draft invoice or bill (post to Accounting)");
            out.println("10. Register payment (full or partial)");
            out.println("11. List payments");
            out.println("12. Set payment terms of draft invoice or bill");
            out.println("13. List overdue customer invoices");
            out.println("14. Send overdue reminders");
            out.println("15. List sent reminders");
            out.println("16. AR/AP aging report");
            out.println("0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> out.print(InvoicingView.list(service.listInvoices()));
                    case 2 -> list(InvoiceType.CUSTOMER_INVOICE, out);
                    case 3 -> list(InvoiceType.VENDOR_BILL, out);
                    case 4 -> viewInvoice(in, out);
                    case 5 -> createCustomerInvoice(in, out);
                    case 6 -> createVendorBill(in, out);
                    case 7 -> editInvoice(in, out);
                    case 8 -> cancelInvoice(in, out);
                    case 9 -> validateInvoice(in, out);
                    case 10 -> registerPayment(in, out);
                    case 11 -> out.print(InvoicingView.payments(service.listPayments()));
                    case 12 -> setPaymentTerm(in, out);
                    case 13 -> out.print(InvoicingView.overdue(service.listOverdueInvoices()));
                    case 14 -> out.print(InvoicingView.sentReminders(service.sendOverdueReminders()));
                    case 15 -> out.print(InvoicingView.reminders(service.listReminders()));
                    case 16 -> {
                        out.print(InvoicingView.aging(service.agingReport(InvoiceType.CUSTOMER_INVOICE)));
                        out.println();
                        out.print(InvoicingView.aging(service.agingReport(InvoiceType.VENDOR_BILL)));
                    }
                    default -> out.println("Unknown option.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                out.print(InvoicingView.error(e.getMessage()));
            }
        }
    }

    private void list(InvoiceType type, PrintStream out) {
        out.print(InvoicingView.list(type, service.listInvoices(type)));
    }

    private void viewInvoice(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        service.findInvoice(id).ifPresentOrElse(
                invoice -> out.print(InvoicingView.detail(invoice, service.listPayments(id))),
                () -> out.print(InvoicingView.error("Unknown invoice: " + id)));
    }

    private void createCustomerInvoice(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Sales order id: ");
        String customerId = orderId == null ? null : in.readRequired("Customer id: ");
        String name = customerId == null ? null : in.readRequired("Customer name: ");
        String amount = name == null ? null : in.readRequired("Amount (RM): ");
        if (amount == null) {
            return;
        }
        out.print(InvoicingView.created(
                service.createCustomerInvoice(orderId, customerId, name, InvoicingInput.amount(amount))));
    }

    private void createVendorBill(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Purchase order id: ");
        String vendorId = orderId == null ? null : in.readRequired("Vendor id: ");
        String name = vendorId == null ? null : in.readRequired("Vendor name: ");
        String amount = name == null ? null : in.readRequired("Amount (RM): ");
        if (amount == null) {
            return;
        }
        out.print(InvoicingView.created(
                service.createVendorBill(orderId, vendorId, name, InvoicingInput.amount(amount))));
    }

    private void editInvoice(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        Optional<Invoice> found = service.findInvoice(id);
        if (found.isEmpty()) {
            out.print(InvoicingView.error("Unknown invoice: " + id));
            return;
        }
        Invoice current = found.get();
        String amount = in.readLine("New amount (RM) (blank = keep " + current.amount() + "): ");
        String date = amount == null ? null
                : in.readLine("New invoice date, yyyy-mm-dd (blank = keep " + current.invoiceDate() + "): ");
        if (date == null) {
            return;
        }
        out.print(InvoicingView.updated(service.updateDraftInvoice(id,
                InvoicingInput.amount(amount, current.amount()),
                InvoicingInput.date(date, current.invoiceDate()))));
    }

    private void cancelInvoice(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        out.print(InvoicingView.cancelled(service.cancelInvoice(id)));
    }

    private void validateInvoice(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        out.print(InvoicingView.validated(service.validateInvoice(id)));
    }

    private void registerPayment(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        Optional<Invoice> found = service.findInvoice(id);
        if (found.isEmpty()) {
            out.print(InvoicingView.error("Unknown invoice: " + id));
            return;
        }
        Money due = found.get().amountDue();
        String amount = in.readLine("Amount (RM) (blank = pay in full, " + due + "): ");
        String date = amount == null ? null : in.readLine("Payment date, yyyy-mm-dd (blank = today): ");
        if (date == null) {
            return;
        }
        out.print(InvoicingView.paid(service.registerPayment(id,
                InvoicingInput.amount(amount, due),
                InvoicingInput.date(date, LocalDate.now()))));
    }

    private void setPaymentTerm(ConsoleInput in, PrintStream out) {
        String id = in.readRequired("Invoice or bill id: ");
        if (id == null) {
            return;
        }
        out.print(InvoicingView.paymentTerms());
        Integer number = in.readInt("Choose terms: ");
        if (number == null) {
            return;
        }
        PaymentTerm[] terms = PaymentTerm.values();
        if (number < 1 || number > terms.length) {
            throw new IllegalArgumentException("Unknown payment terms: " + number);
        }
        Invoice updated = service.setPaymentTerm(id, terms[number - 1]);
        out.println("Updated " + updated.id() + ". It is now due on " + updated.dueDate() + ".");
        out.print(InvoicingView.detail(updated));
    }
}
