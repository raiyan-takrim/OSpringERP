package com.ospringerp.sales.api;

/**
 * Thrown when a quotation has an above-threshold discount that has not been approved by a manager
 * (UC-SAL-05).
 */
public class DiscountApprovalRequiredException extends IllegalStateException {

    private final String orderId;
    private final DiscountApprovalStatus discountStatus;

    public DiscountApprovalRequiredException(String orderId, DiscountApprovalStatus discountStatus, String message) {
        super(message);
        this.orderId = orderId;
        this.discountStatus = discountStatus;
    }

    public String orderId() {
        return orderId;
    }

    public DiscountApprovalStatus discountStatus() {
        return discountStatus;
    }
}
