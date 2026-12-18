package com.ospringerp.procurement.api;

import java.util.List;

/**
 * Outcome of generating draft purchase orders for low-stock items.
 *
 * @param createdOrders   the new DRAFT purchase orders (one per vendor)
 * @param skippedProducts one line per low-stock product that was not ordered, with the reason
 */
public record LowStockReorderResult(List<PurchaseOrder> createdOrders, List<String> skippedProducts) {

    public LowStockReorderResult {
        createdOrders = List.copyOf(createdOrders);
        skippedProducts = List.copyOf(skippedProducts);
    }
}
