package com.ospringerp.inventory.api;

import java.util.List;

/**
 * Goods to send to a customer, created from a confirmed sales order.
 *
 * @param id               e.g. "DO-001"
 * @param sourceDocumentId the sales order, e.g. "SO-002"
 * @param customerId       e.g. "C-002" (Customer is owned by Sales)
 */
public record DeliveryOrder(String id, String sourceDocumentId, String customerId, DeliveryStatus status,
                            List<DeliveryLine> lines) {

    public DeliveryOrder {
        lines = List.copyOf(lines);
    }

    public boolean hasBackOrder() {
        return lines.stream().anyMatch(line -> line.backOrderQty() > 0);
    }
}
