package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * A quotation or sales order with its lines, discount approval state and linked delivery order.
 * {@code customerId} refers to a {@link Customer}.
 */
public record SalesOrder(
        String id,
        String customerId,
        LocalDate orderDate,
        OrderStatus status,
        List<OrderLine> lines,
        BigDecimal discountPercent,
        DiscountApprovalStatus discountStatus,
        String discountDecisionBy,
        String discountDecisionNote,
        String deliveryOrderId) {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public SalesOrder {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(orderDate, "orderDate");
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("A sales order needs at least one line");
        }
        discountPercent = (discountPercent == null ? BigDecimal.ZERO : discountPercent)
                .setScale(2, RoundingMode.HALF_UP);
        if (discountPercent.signum() < 0 || discountPercent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("discountPercent must be between 0 and 100");
        }
        discountStatus = discountStatus == null ? DiscountApprovalStatus.NOT_REQUIRED : discountStatus;
    }

    /** Convenience constructor for a standard order with no discount or delivery order yet. */
    public SalesOrder(String id, String customerId, LocalDate orderDate, OrderStatus status, List<OrderLine> lines) {
        this(id, customerId, orderDate, status, lines, BigDecimal.ZERO,
                DiscountApprovalStatus.NOT_REQUIRED, null, null, null);
    }

    /** Sum of line totals before discount. */
    public Money subtotal() {
        return lines.stream().map(OrderLine::lineTotal).reduce(Money.ZERO, Money::plus);
    }

    /** Monetary discount deducted from the subtotal, rounded half-up to the sen. */
    public Money discountAmount() {
        if (discountPercent.signum() == 0) {
            return Money.ZERO;
        }
        BigDecimal raw = subtotal().amount().multiply(discountPercent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        return new Money(raw);
    }

    /** Net payable total after discount. */
    public Money total() {
        return subtotal().minus(discountAmount());
    }

    public SalesOrder withLines(List<OrderLine> newLines) {
        return new SalesOrder(id, customerId, orderDate, status, newLines,
                discountPercent, discountStatus, discountDecisionBy, discountDecisionNote, deliveryOrderId);
    }

    public SalesOrder withStatus(OrderStatus newStatus) {
        return new SalesOrder(id, customerId, orderDate, newStatus, lines,
                discountPercent, discountStatus, discountDecisionBy, discountDecisionNote, deliveryOrderId);
    }

    public SalesOrder withConfirmation(String newDeliveryOrderId) {
        return new SalesOrder(id, customerId, orderDate, OrderStatus.CONFIRMED, lines,
                discountPercent, discountStatus, discountDecisionBy, discountDecisionNote, newDeliveryOrderId);
    }

    public SalesOrder withDiscount(BigDecimal newDiscountPercent, DiscountApprovalStatus newDiscountStatus,
                                   String decisionBy, String decisionNote) {
        return new SalesOrder(id, customerId, orderDate, status, lines,
                newDiscountPercent, newDiscountStatus, decisionBy, decisionNote, deliveryOrderId);
    }
}
