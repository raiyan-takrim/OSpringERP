package com.ospringerp.sales.spring;

import com.ospringerp.common.Money;
import com.ospringerp.common.console.ConsoleInput;
import com.ospringerp.common.console.ModuleMenu;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.sales.api.ConfirmationResult;
import com.ospringerp.sales.api.CreditCheckResult;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesOrderNotFoundException;
import com.ospringerp.sales.api.SalesReturn;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.view.SalesInput;
import com.ospringerp.sales.core.view.SalesView;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Sales Order Management sub-menu, collected automatically by the main menu. */
@Component
public class SalesMenu implements ModuleMenu {

    private final SalesService salesService;

    public SalesMenu(SalesService salesService) {
        this.salesService = salesService;
    }

    @Override
    public int order() {
        return 1;
    }

    @Override
    public String title() {
        return "Sales Order Management";
    }

    @Override
    public void open(ConsoleInput in, PrintStream out) {
        while (true) {
            out.println();
            out.println("--- " + title() + " ---");
            out.println("  [Quotations, Orders & Customers]");
            out.println(" 1. List sales orders");
            out.println(" 2. View sales order details");
            out.println(" 3. List customers");
            out.println(" 4. Add customer");
            out.println(" 5. Create quotation");
            out.println(" 6. Edit quotation line (qty 0 removes)");
            out.println(" 7. Delete draft quotation");
            out.println(" 8. Cancel sales order");
            out.println(" 9. Check if stock can fulfil a quantity");
            out.println("  [Confirmation, Credit & Invoicing]");
            out.println("10. Check customer credit limit for an order");
            out.println("11. Confirm sales order and generate delivery order");
            out.println("12. Invoice sales order");
            out.println("  [Discount Approval (>10%)]");
            out.println("13. Apply discount to quotation");
            out.println("14. List pending discount approvals");
            out.println("15. Approve pending discount");
            out.println("16. Reject pending discount");
            out.println("  [Sales Returns]");
            out.println("17. Process sales return (stock reversal)");
            out.println("18. List sales returns");
            out.println(" 0. Back");
            Integer choice = in.readInt("Choose: ");
            if (choice == null || choice == 0) {
                return;
            }
            switch (choice) {
                case 1 -> out.print(SalesView.orders(salesService.listOrders(), salesService.listCustomers()));
                case 2 -> viewOrder(in, out);
                case 3 -> out.print(SalesView.customers(salesService.listCustomers()));
                case 4 -> addCustomer(in, out);
                case 5 -> createQuotation(in, out);
                case 6 -> editQuotationLine(in, out);
                case 7 -> deleteQuotation(in, out);
                case 8 -> cancelOrder(in, out);
                case 9 -> checkFulfilment(in, out);
                case 10 -> checkCreditLimit(in, out);
                case 11 -> confirmOrder(in, out);
                case 12 -> invoiceOrder(in, out);
                case 13 -> applyDiscount(in, out);
                case 14 -> out.print(SalesView.pendingDiscounts(
                        salesService.listPendingDiscountApprovals(), salesService.listCustomers()));
                case 15 -> approveDiscount(in, out);
                case 16 -> rejectDiscount(in, out);
                case 17 -> processReturn(in, out);
                case 18 -> listReturns(in, out);
                default -> out.println("Unknown option.");
            }
        }
    }

    private void viewOrder(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Order id (e.g. SO-001): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> {
            SalesOrder order = salesService.findOrder(orderId)
                    .orElseThrow(() -> new SalesOrderNotFoundException(orderId));
            Customer customer = salesService.findCustomer(order.customerId()).orElse(null);
            return SalesView.orderDetail(order, customer, salesService.listReturnsForOrder(order.id()));
        });
    }

    private void addCustomer(ConsoleInput in, PrintStream out) {
        String name = in.readRequired("Customer name: ");
        String limitText = name == null ? null : in.readRequired("Credit limit in RM (e.g. 15000.00): ");
        if (limitText == null) {
            return;
        }
        run(out, () -> SalesView.customerAdded(salesService.addCustomer(name, SalesInput.money(limitText))));
    }

    private void createQuotation(ConsoleInput in, PrintStream out) {
        String customerId = in.readRequired("Customer id (e.g. C-001): ");
        if (customerId == null) {
            return;
        }
        List<OrderLine> lines = new ArrayList<>();
        out.println("Enter lines as productId:qty:unitPrice (e.g. P-004:5:420.00). Blank line to finish.");
        while (true) {
            String raw = in.readLine("Line " + (lines.size() + 1) + ": ");
            if (raw == null) {
                return;
            }
            if (raw.isEmpty()) {
                break;
            }
            try {
                lines.add(SalesInput.orderLine(raw));
            } catch (RuntimeException e) {
                out.print(SalesView.error(e.getMessage()));
            }
        }
        String discountText = in.readLine("Discount % (blank for 0, >10% requires manager approval): ");
        if (discountText == null) {
            return;
        }
        run(out, () -> {
            BigDecimal discount = SalesInput.percent(discountText);
            SalesOrder created = salesService.createQuotation(customerId, lines, discount);
            Customer customer = salesService.findCustomer(created.customerId()).orElse(null);
            return SalesView.quotationCreated(created, customer);
        });
    }

    private void editQuotationLine(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id (e.g. SO-001): ");
        String productId = orderId == null ? null : in.readRequired("Product id (e.g. P-005): ");
        String qtyText = productId == null ? null : in.readRequired("New quantity (0 to remove line): ");
        if (qtyText == null) {
            return;
        }
        String priceText = in.readLine("Unit price in RM (blank to keep existing price): ");
        if (priceText == null) {
            return;
        }
        run(out, () -> {
            int qty = SalesInput.nonNegativeInt(qtyText, "Quantity");
            Money price = priceText.isBlank() ? null : SalesInput.positiveMoney(priceText);
            SalesOrder updated = salesService.updateQuotationLine(orderId, productId, qty, price);
            Customer customer = salesService.findCustomer(updated.customerId()).orElse(null);
            return SalesView.quotationUpdated(updated, customer);
        });
    }

    private void deleteQuotation(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id to delete (e.g. SO-005): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> {
            salesService.deleteQuotation(orderId);
            return SalesView.quotationDeleted(orderId);
        });
    }

    private void cancelOrder(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Order id to cancel (e.g. SO-001): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> SalesView.orderCancelled(salesService.cancelOrder(orderId)));
    }

    private void checkFulfilment(ConsoleInput in, PrintStream out) {
        String productId = in.readRequired("Product id (e.g. P-005): ");
        Integer qty = productId == null ? null : in.readInt("Quantity: ");
        if (qty == null) {
            return;
        }
        run(out, () -> SalesView.fulfilment(salesService.canFulfil(productId, qty)));
    }

    private void checkCreditLimit(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Order id (e.g. SO-005): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> {
            CreditCheckResult result = salesService.checkCreditLimit(orderId);
            return SalesView.creditCheck(orderId, result);
        });
    }

    private void confirmOrder(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id to confirm (e.g. SO-001): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> {
            ConfirmationResult result = salesService.confirmOrder(orderId);
            return SalesView.orderConfirmed(result);
        });
    }

    private void invoiceOrder(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Confirmed order id to invoice (e.g. SO-002): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> {
            Invoice invoice = salesService.invoiceOrder(orderId);
            SalesOrder order = salesService.findOrder(orderId).orElseThrow();
            return SalesView.orderInvoiced(order, invoice);
        });
    }

    private void applyDiscount(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id (e.g. SO-001): ");
        String percentText = orderId == null ? null : in.readRequired("Discount % (0..50, >10 requires approval): ");
        if (percentText == null) {
            return;
        }
        run(out, () -> SalesView.discountApplied(
                salesService.applyDiscount(orderId, SalesInput.percent(percentText))));
    }

    private void approveDiscount(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id (e.g. SO-006): ");
        String approver = orderId == null ? null : in.readRequired("Manager name: ");
        if (approver == null) {
            return;
        }
        String note = in.readLine("Approval note (blank for 'Approved'): ");
        if (note == null) {
            return;
        }
        run(out, () -> SalesView.discountDecision(salesService.approveDiscount(orderId, approver, note)));
    }

    private void rejectDiscount(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Quotation id (e.g. SO-006): ");
        String approver = orderId == null ? null : in.readRequired("Manager name: ");
        String reason = approver == null ? null : in.readRequired("Rejection reason: ");
        if (reason == null) {
            return;
        }
        run(out, () -> SalesView.discountDecision(salesService.rejectDiscount(orderId, approver, reason)));
    }

    private void processReturn(ConsoleInput in, PrintStream out) {
        String orderId = in.readRequired("Invoiced/Delivered order id (e.g. SO-003): ");
        String productId = orderId == null ? null : in.readRequired("Product id (e.g. P-004): ");
        Integer qty = productId == null ? null : in.readInt("Quantity returned: ");
        String reason = qty == null ? null : in.readRequired("Return reason: ");
        if (reason == null) {
            return;
        }
        run(out, () -> {
            SalesReturn result = salesService.processReturn(orderId, productId, qty, reason);
            return SalesView.returnProcessed(result);
        });
    }

    private void listReturns(ConsoleInput in, PrintStream out) {
        String orderId = in.readLine("Filter by order id (blank for all): ");
        if (orderId == null) {
            return;
        }
        run(out, () -> SalesView.returns(orderId.isBlank()
                ? salesService.listReturns()
                : salesService.listReturnsForOrder(orderId)));
    }

    private static void run(PrintStream out, java.util.function.Supplier<String> action) {
        try {
            out.print(action.get());
        } catch (RuntimeException e) {
            out.print(SalesView.error(e.getMessage()));
        }
    }
}
