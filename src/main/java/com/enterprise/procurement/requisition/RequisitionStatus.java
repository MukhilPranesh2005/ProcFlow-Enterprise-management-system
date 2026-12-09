package com.enterprise.procurement.requisition;

/**
 * Requisition lifecycle statuses supporting multi-tier approval workflow and exception handling.
 */
public enum RequisitionStatus {
    DRAFT,
    SUBMITTED,
    PENDING_APPROVAL,
    APPROVED,
    REJECTED,
    REVISION_REQUIRED,
    FLAGGED_FOR_COMPLIANCE,
    CANCELLED,
    PO_GENERATED
}
