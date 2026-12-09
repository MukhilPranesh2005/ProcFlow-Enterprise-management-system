package com.enterprise.procurement.requisition;

/**
 * Status of individual steps in the multi-tier approval chain.
 */
public enum StepStatus {
    WAITING,
    PENDING,
    APPROVED,
    REJECTED,
    REVISED,
    SKIPPED
}
