package com.ospringerp.sales.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.Objects;

/**
 * A processed customer sales return with stock reversal in Inventory (UC-SAL-06).
 */
public record SalesReturn(
        String id,
        String orderId,
        String customerId,
        String productId,
        int qtyReturned,
        Money refundAmount,
        String reason,
        LocalDate returnDate) {

    public SalesReturn {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(productId, "productId");
        if (qtyReturned <= 0) {
            throw new IllegalArgumentException("qtyReturned must be greater than 0");
        }
        Objects.requireNonNull(refundAmount, "refundAmount");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank");
        }
        Objects.requireNonNull(returnDate, "returnDate");
    }
}
