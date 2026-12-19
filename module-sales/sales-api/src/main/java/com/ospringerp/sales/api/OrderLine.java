package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import java.util.Objects;

/** One product line of a sales order. {@code productId} refers to an Inventory product. */
public record OrderLine(String productId, int qty, Money unitPrice) {

    public OrderLine {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId must not be blank");
        }
        if (qty <= 0) {
            throw new IllegalArgumentException("qty must be greater than 0");
        }
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (unitPrice.compareTo(Money.ZERO) <= 0) {
            throw new IllegalArgumentException("unitPrice must be greater than 0");
        }
    }

    public Money lineTotal() {
        return unitPrice.times(qty);
    }
}
