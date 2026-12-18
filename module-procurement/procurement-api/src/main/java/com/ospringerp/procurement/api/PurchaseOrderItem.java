package com.ospringerp.procurement.api;

import java.util.Objects;

/**
 * What to order when creating a purchase order: a product and a quantity. The unit price and lead time come
 * from the supplier price list.
 */
public record PurchaseOrderItem(String productId, int qty) {

    public PurchaseOrderItem {
        Objects.requireNonNull(productId, "productId");
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
    }
}
