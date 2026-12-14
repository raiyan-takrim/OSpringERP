package com.ospringerp.inventory.api;

/**
 * One product line of a delivery order.
 *
 * @param qtyOrdered  quantity the customer ordered
 * @param qtyReserved quantity already reserved for this delivery (the rest is a back order)
 */
public record DeliveryLine(String productId, int qtyOrdered, int qtyReserved) {

    public DeliveryLine {
        if (qtyOrdered <= 0) {
            throw new IllegalArgumentException("qtyOrdered must be greater than 0");
        }
        if (qtyReserved < 0 || qtyReserved > qtyOrdered) {
            throw new IllegalArgumentException("qtyReserved must be between 0 and qtyOrdered");
        }
    }

    /** A line as Sales sends it: nothing reserved yet. */
    public static DeliveryLine of(String productId, int qty) {
        return new DeliveryLine(productId, qty, 0);
    }

    public int backOrderQty() {
        return qtyOrdered - qtyReserved;
    }
}
