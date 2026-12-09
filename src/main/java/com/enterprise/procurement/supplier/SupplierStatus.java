package com.enterprise.procurement.supplier;

/**
 * Status lifecycle states for a supplier.
 */
public enum SupplierStatus {
    DRAFT,
    PENDING_APPROVAL,
    ACTIVE,
    INACTIVE,
    BLACKLISTED;

    /**
     * Validates whether transition from this status to target status is permitted.
     */
    public boolean canTransitionTo(SupplierStatus target) {
        if (this == target) {
            return true;
        }
        return switch (this) {
            case DRAFT -> target == PENDING_APPROVAL || target == INACTIVE;
            case PENDING_APPROVAL -> target == ACTIVE || target == DRAFT || target == BLACKLISTED;
            case ACTIVE -> target == INACTIVE || target == BLACKLISTED;
            case INACTIVE -> target == PENDING_APPROVAL || target == ACTIVE || target == BLACKLISTED;
            case BLACKLISTED -> target == PENDING_APPROVAL; // requires re-evaluation to leave blacklist
        };
    }
}
