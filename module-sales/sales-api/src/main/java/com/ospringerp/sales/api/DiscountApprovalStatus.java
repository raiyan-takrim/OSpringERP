package com.ospringerp.sales.api;

/** Approval workflow state for a quotation's percentage discount (UC-SAL-05). */
public enum DiscountApprovalStatus {
    /** No discount applied (0%). */
    NOT_REQUIRED,
    /** Discount is within the salesperson's self-approval threshold (<= 10%). */
    AUTO_APPROVED,
    /** Discount exceeds the threshold (> 10%) and awaits manager approval before confirmation. */
    PENDING_APPROVAL,
    /** Manager approved the above-threshold discount. */
    APPROVED,
    /** Manager rejected the discount; the quotation must be revised before confirmation. */
    REJECTED
}
