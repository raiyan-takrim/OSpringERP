package com.ospringerp.sales.api;

import com.ospringerp.common.Money;

/** One product line of a sales order. {@code productId} refers to an Inventory product. */
public record OrderLine(String productId, int qty, Money unitPrice) {

    public OrderLine {
        if (qty <= 0) {
            throw new IllegalArgumentException("qty must be greater than 0");
        }
    }

    public Money lineTotal() {
        return unitPrice.times(qty);
    }
}
