package com.ospringerp.inventory.api;

/**
 * A stockable product (raw material or finished good).
 *
 * @param id          internal id, e.g. "P-001"
 * @param sku         stock keeping unit printed on labels
 * @param name        display name
 * @param category    e.g. "Raw Material", "Finished Good"
 * @param uom         unit of measure, e.g. "pcs", "box", "m"
 * @param qtyOnHand   physical quantity in the warehouse
 * @param qtyReserved quantity promised to deliveries but not yet shipped
 * @param minQty      reorder point: below this the product is low on stock
 * @param maxQty      target maximum stock level (used for reorder suggestions)
 */
public record Product(String id, String sku, String name, String category, String uom,
                      int qtyOnHand, int qtyReserved, int minQty, int maxQty) {

    public Product {
        if (qtyOnHand < 0 || qtyReserved < 0 || minQty < 0 || maxQty < 0) {
            throw new IllegalArgumentException("quantities must not be negative");
        }
        if (qtyReserved > qtyOnHand) {
            throw new IllegalArgumentException("cannot reserve more than on hand");
        }
    }

    /** Quantity that can still be promised: on hand minus reserved. */
    public int available() {
        return qtyOnHand - qtyReserved;
    }

    /** True when the available quantity has fallen below the minimum level. */
    public boolean isLowStock() {
        return available() < minQty;
    }

    /** Copy of this product with a different on-hand quantity. */
    public Product withQtyOnHand(int newQtyOnHand) {
        return new Product(id, sku, name, category, uom, newQtyOnHand, qtyReserved, minQty, maxQty);
    }

    /** Copy of this product with a different reserved quantity. */
    public Product withQtyReserved(int newQtyReserved) {
        return new Product(id, sku, name, category, uom, qtyOnHand, newQtyReserved, minQty, maxQty);
    }
}
