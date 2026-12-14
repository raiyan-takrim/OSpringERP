package com.ospringerp.procurement.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;

/** {@code vendorId} refers to a {@link Vendor}. PLACEHOLDER - owner replaces: minimal PurchaseOrder record - extend it with the fields your use cases need. */
public record PurchaseOrder(String id, String vendorId, LocalDate orderDate, String status, Money total) {
}
