package com.ospringerp.sales.osgi;

import com.ospringerp.common.Money;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesOrderNotFoundException;
import com.ospringerp.sales.api.SalesService;
import com.ospringerp.sales.core.view.SalesInput;
import com.ospringerp.sales.core.view.SalesView;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Gogo shell commands, scope {@code sales}. Every public method matches one command in {@link #FUNCTIONS}
 * and prints the exact {@link SalesView} output used by the Spring Boot menu.
 */
public class SalesCommands {

    /** Command names registered as {@code osgi.command.function} by {@link SalesActivator}. */
    static final String[] FUNCTIONS = {
            "list", "view", "customers", "addcustomer", "create", "edit", "delete", "cancel", "check",
            "credit", "confirm", "invoice",
            "discount", "discounts", "approvediscount", "rejectdiscount",
            "returnitem", "returns"};

    private final SalesService service;

    public SalesCommands(SalesService service) {
        this.service = service;
    }

    // ------------------------------------------------------------------ UC-SAL-01

    /** {@code sales:list} */
    public void list() {
        show(() -> SalesView.orders(service.listOrders(), service.listCustomers()));
    }

    /** {@code sales:view SO-001} */
    public void view(String orderId) {
        show(() -> {
            SalesOrder order = service.findOrder(orderId)
                    .orElseThrow(() -> new SalesOrderNotFoundException(orderId));
            Customer customer = service.findCustomer(order.customerId()).orElse(null);
            return SalesView.orderDetail(order, customer, service.listReturnsForOrder(order.id()));
        });
    }

    /** {@code sales:customers} */
    public void customers() {
        show(() -> SalesView.customers(service.listCustomers()));
    }

    /** {@code sales:addcustomer "Perabot Indah Sdn Bhd" 15000.00} */
    public void addcustomer(String name, String creditLimit) {
        show(() -> SalesView.customerAdded(service.addCustomer(name, SalesInput.money(creditLimit))));
    }

    /**
     * {@code sales:create C-004 P-004:2:420.00} or with trailing discount {@code sales:create C-004 P-004:2:420.00 5}.
     */
    public void create(String customerId, String... specs) {
        show(() -> {
            if (specs == null || specs.length == 0) {
                throw new IllegalArgumentException(
                        "Provide at least one line (productId:qty:unitPrice), e.g. sales:create C-001 P-004:5:420");
            }
            BigDecimal discount = BigDecimal.ZERO;
            String[] lineSpecs = specs;
            String last = specs[specs.length - 1];
            if (!last.contains(":")) {
                discount = SalesInput.percent(last);
                lineSpecs = Arrays.copyOf(specs, specs.length - 1);
            }
            List<OrderLine> lines = Arrays.stream(lineSpecs).map(SalesInput::orderLine).toList();
            SalesOrder created = service.createQuotation(customerId, lines, discount);
            Customer customer = service.findCustomer(created.customerId()).orElse(null);
            return SalesView.quotationCreated(created, customer);
        });
    }

    /** {@code sales:edit SO-007 P-004 3} (keeps existing price, or 0 removes line). */
    public void edit(String orderId, String productId, int qty) {
        edit(orderId, productId, qty, null);
    }

    /** {@code sales:edit SO-007 P-004 3 420.00} (updates qty & price or adds a new line). */
    public void edit(String orderId, String productId, int qty, String unitPrice) {
        show(() -> {
            Money price = (unitPrice == null || unitPrice.isBlank()) ? null : SalesInput.positiveMoney(unitPrice);
            SalesOrder updated = service.updateQuotationLine(orderId, productId, qty, price);
            Customer customer = service.findCustomer(updated.customerId()).orElse(null);
            return SalesView.quotationUpdated(updated, customer);
        });
    }

    /** {@code sales:delete SO-005} */
    public void delete(String orderId) {
        show(() -> {
            service.deleteQuotation(orderId);
            return SalesView.quotationDeleted(orderId);
        });
    }

    /** {@code sales:cancel SO-001} */
    public void cancel(String orderId) {
        show(() -> SalesView.orderCancelled(service.cancelOrder(orderId)));
    }

    /** {@code sales:check P-005 4} */
    public void check(String productId, int qty) {
        show(() -> SalesView.fulfilment(service.canFulfil(productId, qty)));
    }

    // ------------------------------------------------------------------ UC-SAL-02 & UC-SAL-03

    /** {@code sales:credit SO-005} */
    public void credit(String orderId) {
        show(() -> SalesView.creditCheck(orderId, service.checkCreditLimit(orderId)));
    }

    /** {@code sales:confirm SO-001} */
    public void confirm(String orderId) {
        show(() -> SalesView.orderConfirmed(service.confirmOrder(orderId)));
    }

    // ------------------------------------------------------------------ UC-SAL-04

    /** {@code sales:invoice SO-002} */
    public void invoice(String orderId) {
        show(() -> {
            Invoice inv = service.invoiceOrder(orderId);
            SalesOrder order = service.findOrder(orderId).orElseThrow();
            return SalesView.orderInvoiced(order, inv);
        });
    }

    // ------------------------------------------------------------------ UC-SAL-05

    /** {@code sales:discount SO-001 12} */
    public void discount(String orderId, String percent) {
        show(() -> SalesView.discountApplied(service.applyDiscount(orderId, SalesInput.percent(percent))));
    }

    /** {@code sales:discounts} */
    public void discounts() {
        show(() -> SalesView.pendingDiscounts(service.listPendingDiscountApprovals(), service.listCustomers()));
    }

    /** {@code sales:approvediscount SO-006 "Puan Lina"} */
    public void approvediscount(String orderId, String approver) {
        approvediscount(orderId, approver, "Approved");
    }

    /** {@code sales:approvediscount SO-006 "Puan Lina" "Bulk buyer"} */
    public void approvediscount(String orderId, String approver, String note) {
        show(() -> SalesView.discountDecision(service.approveDiscount(orderId, approver, note)));
    }

    /** {@code sales:rejectdiscount SO-001 "Puan Lina" "Margin too low"} */
    public void rejectdiscount(String orderId, String approver, String reason) {
        show(() -> SalesView.discountDecision(service.rejectDiscount(orderId, approver, reason)));
    }

    // ------------------------------------------------------------------ UC-SAL-06

    /** {@code sales:returnitem SO-003 P-004 2 "Scratched armrests"} */
    public void returnitem(String orderId, String productId, int qty, String reason) {
        show(() -> SalesView.returnProcessed(service.processReturn(orderId, productId, qty, reason)));
    }

    /** {@code sales:returns} */
    public void returns() {
        show(() -> SalesView.returns(service.listReturns()));
    }

    /** {@code sales:returns SO-003} */
    public void returns(String orderId) {
        show(() -> SalesView.returns(service.listReturnsForOrder(orderId)));
    }

    private static void show(Supplier<String> render) {
        try {
            System.out.print(render.get());
        } catch (RuntimeException e) {
            System.out.print(SalesView.error(e.getMessage()));
        }
    }
}
