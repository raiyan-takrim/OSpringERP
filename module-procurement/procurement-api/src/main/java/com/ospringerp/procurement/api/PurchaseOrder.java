package com.ospringerp.procurement.api;

import com.ospringerp.common.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * A purchase order to one vendor. {@code vendorId} refers to a {@link Vendor}.
 *
 * @param id            e.g. "PO-001"
 * @param vendorId      e.g. "V-001"
 * @param orderDate     date the PO was created
 * @param expectedDate  date the vendor promised delivery (order date + lead time)
 * @param status        see {@link PurchaseOrderStatus}
 * @param lines         at least one line
 * @param receivedDate  date the LAST goods arrived; null until fully received
 * @param requisitionId requisition this PO was created from, or null
 */
public record PurchaseOrder(String id, String vendorId, LocalDate orderDate, LocalDate expectedDate,
                            PurchaseOrderStatus status, List<PurchaseOrderLine> lines,
                            LocalDate receivedDate, String requisitionId) {

    public PurchaseOrder {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(vendorId, "vendorId");
        Objects.requireNonNull(orderDate, "orderDate");
        Objects.requireNonNull(expectedDate, "expectedDate");
        Objects.requireNonNull(status, "status");
        lines = List.copyOf(lines);
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("A purchase order needs at least one line");
        }
    }

    /** Sum of all line totals. */
    public Money total() {
        return lines.stream().map(PurchaseOrderLine::lineTotal).reduce(Money.ZERO, Money::plus);
    }

    public boolean isFullyReceived() {
        return lines.stream().allMatch(PurchaseOrderLine::isFullyReceived);
    }

    public boolean hasReceivedAnything() {
        return lines.stream().anyMatch(line -> line.qtyReceived() > 0);
    }

    /** True if fully received on or before the expected date. */
    public boolean isOnTime() {
        return receivedDate != null && !receivedDate.isAfter(expectedDate);
    }

    public PurchaseOrder withStatus(PurchaseOrderStatus newStatus) {
        return new PurchaseOrder(id, vendorId, orderDate, expectedDate, newStatus, lines, receivedDate, requisitionId);
    }

    public PurchaseOrder withLines(List<PurchaseOrderLine> newLines) {
        return new PurchaseOrder(id, vendorId, orderDate, expectedDate, status, newLines, receivedDate, requisitionId);
    }

    public PurchaseOrder withReceipt(List<PurchaseOrderLine> newLines, PurchaseOrderStatus newStatus,
                                     LocalDate newReceivedDate) {
        return new PurchaseOrder(id, vendorId, orderDate, expectedDate, newStatus, newLines, newReceivedDate,
                requisitionId);
    }
}
