package com.ospringerp.sales.api;

import com.ospringerp.inventory.api.DeliveryOrder;
import java.util.Objects;

/** Result of confirming a sales order (UC-SAL-02 + UC-SAL-03). */
public record ConfirmationResult(
        SalesOrder order,
        DeliveryOrder deliveryOrder,
        CreditCheckResult creditCheck) {

    public ConfirmationResult {
        Objects.requireNonNull(order, "order");
        Objects.requireNonNull(deliveryOrder, "deliveryOrder");
        Objects.requireNonNull(creditCheck, "creditCheck");
    }
}
