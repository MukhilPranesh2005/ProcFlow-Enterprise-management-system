package com.enterprise.procurement.order;

/**
 * Lifecycle states of an enterprise Purchase Order.
 */
public enum OrderStatus {
    DRAFT,
    ISSUED,
    CONFIRMED,
    PARTIALLY_DELIVERED,
    DELIVERED,
    CLOSED,
    CANCELLED
}
