package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;

/** A quotation or sales order with its lines. {@code customerId} refers to a {@link Customer}. */
public record SalesOrder(String id, String customerId, LocalDate orderDate, OrderStatus status,
                         List<OrderLine> lines) {

    public SalesOrder {
        lines = List.copyOf(lines);
    }

    public Money total() {
        return lines.stream().map(OrderLine::lineTotal).reduce(Money.ZERO, Money::plus);
    }
}
