package com.ospringerp.sales.core.view;

import com.ospringerp.common.ConsoleTable;
import com.ospringerp.inventory.api.DeliveryLine;
import com.ospringerp.inventory.api.DeliveryOrder;
import com.ospringerp.invoicing.api.Invoice;
import com.ospringerp.sales.api.ConfirmationResult;
import com.ospringerp.sales.api.CreditCheckResult;
import com.ospringerp.sales.api.Customer;
import com.ospringerp.sales.api.DiscountApprovalStatus;
import com.ospringerp.sales.api.FulfilmentCheck;
import com.ospringerp.sales.api.OrderLine;
import com.ospringerp.sales.api.SalesOrder;
import com.ospringerp.sales.api.SalesReturn;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * All Sales console output, shared identically by the Spring Boot menu and the OSGi Gogo commands.
 */
public final class SalesView {

    private SalesView() {
    }

    public static String orders(List<SalesOrder> orders, List<Customer> customers) {
        Map<String, String> names = customerNames(customers);
        ConsoleTable table = new ConsoleTable(
                "ID", "Customer", "Date", "Status", "Discount", "Lines", "Total");
        for (SalesOrder o : orders) {
            String customer = o.customerId() + " " + names.getOrDefault(o.customerId(), "(unknown)");
            table.addRow(o.id(), customer, o.orderDate(), o.status(),
                    formatDiscount(o), o.lines().size(), o.total());
        }
        return "Sales orders (" + orders.size() + ")\n" + table.render();
    }

    public static String orderDetail(SalesOrder order, Customer customer, List<SalesReturn> returns) {
        StringBuilder sb = new StringBuilder();
        String customerLabel = customer != null
                ? customer.id() + " " + customer.name()
                : order.customerId();
        sb.append(String.format("Sales Order %s [%s]%n", order.id(), order.status()));
        sb.append(String.format("  Customer       : %s%n", customerLabel));
        sb.append(String.format("  Order Date     : %s%n", order.orderDate()));
        if (order.deliveryOrderId() != null) {
            sb.append(String.format("  Delivery Order : %s%n", order.deliveryOrderId()));
        }
        sb.append(String.format("  Discount       : %s%n", formatDiscount(order)));
        if (order.discountDecisionBy() != null) {
            sb.append(String.format("  Decision By    : %s (%s)%n",
                    order.discountDecisionBy(), order.discountDecisionNote()));
        }

        ConsoleTable lines = new ConsoleTable("Product", "Qty", "Unit Price", "Line Total");
        for (OrderLine line : order.lines()) {
            lines.addRow(line.productId(), line.qty(), line.unitPrice(), line.lineTotal());
        }
        sb.append(lines.render());
        sb.append(String.format("  Subtotal : %s%n", order.subtotal()));
        if (order.discountPercent().signum() > 0) {
            sb.append(String.format("  Discount : -%s (%s%%)%n", order.discountAmount(), order.discountPercent()));
        }
        sb.append(String.format("  Net Total: %s%n", order.total()));

        if (returns != null && !returns.isEmpty()) {
            sb.append("Returns recorded:\n");
            sb.append(returnsTable(returns));
        }
        return sb.toString();
    }

    public static String customers(List<Customer> customers) {
        ConsoleTable table = new ConsoleTable("ID", "Name", "Credit Limit");
        for (Customer c : customers) {
            table.addRow(c.id(), c.name(), c.creditLimit());
        }
        return "Customers (" + customers.size() + ")\n" + table.render();
    }

    public static String customerAdded(Customer customer) {
        return String.format("Customer added: %s %s (Credit Limit: %s)%n",
                customer.id(), customer.name(), customer.creditLimit());
    }

    public static String quotationCreated(SalesOrder order, Customer customer) {
        String notice = order.discountStatus() == DiscountApprovalStatus.PENDING_APPROVAL
                ? " [Manager approval required for " + order.discountPercent() + "% discount]"
                : "";
        return String.format("Created quotation %s for %s (%s). Net Total: %s%s%n",
                order.id(), order.customerId(), customer != null ? customer.name() : "", order.total(), notice)
                + orderDetail(order, customer, List.of());
    }

    public static String quotationUpdated(SalesOrder order, Customer customer) {
        return String.format("Updated quotation %s. Net Total: %s%n", order.id(), order.total())
                + orderDetail(order, customer, List.of());
    }

    public static String quotationDeleted(String orderId) {
        return String.format("Deleted quotation %s.%n", orderId);
    }

    public static String orderCancelled(SalesOrder order) {
        String stockNote = order.deliveryOrderId() != null
                ? " Reserved stock for delivery order " + order.deliveryOrderId() + " released."
                : "";
        return String.format("Cancelled %s.%s%n", order.id(), stockNote);
    }

    public static String fulfilment(FulfilmentCheck c) {
        String verdict = c.canFulfil()
                ? "CAN fulfil"
                : "CANNOT fulfil (short by " + c.shortBy() + ")";
        return String.format("%s %s: requested %d, available %d -> %s%n",
                c.productId(), c.productName(), c.requested(), c.available(), verdict);
    }

    public static String creditCheck(String orderId, CreditCheckResult c) {
        String verdict = c.withinLimit()
                ? "APPROVED (within credit limit)"
                : "EXCEEDED by " + c.exceededBy();
        ConsoleTable table = new ConsoleTable("Field", "Value");
        table.addRow("Sales Order", orderId);
        table.addRow("Customer", c.customerId() + " " + c.customerName());
        table.addRow("Credit Limit", c.creditLimit());
        table.addRow("Current Outstanding", c.currentOutstanding());
        table.addRow("Order Net Total", c.orderTotal());
        table.addRow("Projected Exposure", c.projectedTotal());
        table.addRow("Status", verdict);
        return "Credit limit check\n" + table.render();
    }

    public static String orderConfirmed(ConfirmationResult result) {
        SalesOrder order = result.order();
        DeliveryOrder delivery = result.deliveryOrder();
        CreditCheckResult credit = result.creditCheck();

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Confirmed %s -> Delivery Order %s [%s]%n",
                order.id(), delivery.id(), delivery.status()));
        sb.append(String.format("Credit check passed: projected %s / limit %s%n",
                credit.projectedTotal(), credit.creditLimit()));

        ConsoleTable table = new ConsoleTable("Product", "Ordered", "Reserved", "Back Order");
        for (DeliveryLine line : delivery.lines()) {
            table.addRow(line.productId(), line.qtyOrdered(), line.qtyReserved(), line.backOrderQty());
        }
        sb.append(table.render());
        return sb.toString();
    }

    public static String orderInvoiced(SalesOrder order, Invoice invoice) {
        return String.format(
                "Invoiced %s -> Created %s (%s) for %s (%s), amount %s, due %s.%n",
                order.id(), invoice.id(), invoice.status(), invoice.partnerId(),
                invoice.partnerName(), invoice.amount(), invoice.dueDate());
    }

    public static String discountApplied(SalesOrder order) {
        String statusMsg = switch (order.discountStatus()) {
            case NOT_REQUIRED -> "No discount applied.";
            case AUTO_APPROVED -> "Auto-approved (within 10% threshold).";
            case PENDING_APPROVAL -> "Exceeds 10% threshold -> PENDING MANAGER APPROVAL before confirmation.";
            case APPROVED -> "Approved.";
            case REJECTED -> "Rejected.";
        };
        return String.format("Discount on %s set to %s%% (Subtotal %s -> Net Total %s). %s%n",
                order.id(), order.discountPercent(), order.subtotal(), order.total(), statusMsg);
    }

    public static String pendingDiscounts(List<SalesOrder> orders, List<Customer> customers) {
        if (orders.isEmpty()) {
            return "Pending discount approvals: none.\n";
        }
        Map<String, String> names = customerNames(customers);
        ConsoleTable table = new ConsoleTable("ID", "Customer", "Subtotal", "Discount %", "Net Total", "Status");
        for (SalesOrder o : orders) {
            String customer = o.customerId() + " " + names.getOrDefault(o.customerId(), "(unknown)");
            table.addRow(o.id(), customer, o.subtotal(), o.discountPercent() + "%", o.total(), o.discountStatus());
        }
        return "Pending discount approvals (" + orders.size() + ")\n" + table.render();
    }

    public static String discountDecision(SalesOrder order) {
        return String.format("Discount (%s%%) on %s %s by %s (%s). Net Total: %s%n",
                order.discountPercent(), order.id(), order.discountStatus(),
                order.discountDecisionBy(), order.discountDecisionNote(), order.total());
    }

    public static String returnProcessed(SalesReturn r) {
        return String.format(
                "Processed return %s for %s: %d x %s restocked in Inventory. Refund: %s (Reason: %s)%n",
                r.id(), r.orderId(), r.qtyReturned(), r.productId(), r.refundAmount(), r.reason());
    }

    public static String returns(List<SalesReturn> returns) {
        if (returns.isEmpty()) {
            return "Sales returns: none recorded.\n";
        }
        return "Sales returns (" + returns.size() + ")\n" + returnsTable(returns);
    }

    public static String error(String message) {
        return "ERROR: " + message + System.lineSeparator();
    }

    private static String returnsTable(List<SalesReturn> returns) {
        ConsoleTable table = new ConsoleTable("ID", "Order", "Customer", "Product", "Qty", "Refund", "Date", "Reason");
        for (SalesReturn r : returns) {
            table.addRow(r.id(), r.orderId(), r.customerId(), r.productId(),
                    r.qtyReturned(), r.refundAmount(), r.returnDate(), r.reason());
        }
        return table.render();
    }

    private static Map<String, String> customerNames(List<Customer> customers) {
        return customers.stream().collect(Collectors.toMap(Customer::id, Customer::name, (a, b) -> a));
    }

    private static String formatDiscount(SalesOrder order) {
        if (order.discountPercent().signum() == 0) {
            return "0%";
        }
        return order.discountPercent() + "% (" + order.discountStatus() + ")";
    }
}
