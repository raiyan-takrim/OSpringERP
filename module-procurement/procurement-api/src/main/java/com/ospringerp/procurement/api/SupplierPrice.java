package com.ospringerp.procurement.api;

import com.ospringerp.common.Money;
import java.util.Objects;

/**
 * Supplier price list entry: vendor {@code vendorId} sells product {@code productId} at {@code unitPrice},
 * delivering {@code leadTimeDays} days after the order.
 */
public record SupplierPrice(String vendorId, String productId, Money unitPrice, int leadTimeDays) {

    public SupplierPrice {
        Objects.requireNonNull(vendorId, "vendorId");
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (leadTimeDays < 0) {
            throw new IllegalArgumentException("Lead time must not be negative");
        }
    }
}
