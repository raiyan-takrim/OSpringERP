package com.ospringerp.procurement.api;

import com.ospringerp.common.Money;
import java.util.Objects;

/**
 * One product on a purchase order. {@code productId} refers to an Inventory product; the name is a copy
 * taken when the line was created (see CONTRIBUTING: shared concepts).
 *
 * @param productId   e.g. "P-001"
 * @param productName copy of the product name, for display
 * @param qtyOrdered  quantity ordered, &gt; 0
 * @param qtyReceived quantity received so far, 0..qtyOrdered
 * @param unitPrice   price per unit agreed with the vendor
 */
public record PurchaseOrderLine(String productId, String productName, int qtyOrdered, int qtyReceived, Money unitPrice) {

    public PurchaseOrderLine {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(unitPrice, "unitPrice");
        if (qtyOrdered <= 0) {
            throw new IllegalArgumentException("Quantity ordered must be greater than 0");
        }
        if (qtyReceived < 0 || qtyReceived > qtyOrdered) {
            throw new IllegalArgumentException("Quantity received must be between 0 and " + qtyOrdered);
        }
        if (unitPrice.isNegative()) {
            throw new IllegalArgumentException("Unit price must not be negative");
        }
    }

    /** A new line with nothing received yet. */
    public static PurchaseOrderLine of(String productId, String productName, int qtyOrdered, Money unitPrice) {
        return new PurchaseOrderLine(productId, productName, qtyOrdered, 0, unitPrice);
    }

    public Money lineTotal() {
        return unitPrice.times(qtyOrdered);
    }

    public int qtyRemaining() {
        return qtyOrdered - qtyReceived;
    }

    public boolean isFullyReceived() {
        return qtyReceived == qtyOrdered;
    }

    public PurchaseOrderLine withQtyReceived(int newQtyReceived) {
        return new PurchaseOrderLine(productId, productName, qtyOrdered, newQtyReceived, unitPrice);
    }
}
