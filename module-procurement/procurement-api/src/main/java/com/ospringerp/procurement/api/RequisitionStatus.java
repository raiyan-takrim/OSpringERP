package com.ospringerp.procurement.api;

/** Lifecycle of a purchase requisition: {@code SUBMITTED -> APPROVED} or {@code SUBMITTED -> REJECTED}. */
public enum RequisitionStatus {
    SUBMITTED,
    APPROVED,
    REJECTED
}
