package com.ospringerp.procurement.api;

import java.time.LocalDate;
import java.util.Objects;

/**
 * An internal request to buy a product, approved or rejected by a manager. Approval creates a DRAFT
 * purchase order.
 *
 * @param id              e.g. "PR-001"
 * @param productId       Inventory product id
 * @param qty             quantity requested, &gt; 0
 * @param requestedBy     name of the requester
 * @param reason          why it is needed
 * @param requestDate     date submitted
 * @param status          see {@link RequisitionStatus}
 * @param decidedBy       approver / rejecter, or null while SUBMITTED
 * @param decisionNote    rejection reason (or approval note), or null
 * @param purchaseOrderId draft PO created on approval, or null
 */
public record PurchaseRequisition(String id, String productId, int qty, String requestedBy, String reason,
                                  LocalDate requestDate, RequisitionStatus status, String decidedBy,
                                  String decisionNote, String purchaseOrderId) {

    public PurchaseRequisition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(requestedBy, "requestedBy");
        Objects.requireNonNull(requestDate, "requestDate");
        Objects.requireNonNull(status, "status");
        if (qty <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }
    }
}
