package com.enterprise.procurement.common.exception;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }

    public InvalidStatusTransitionException(String entityName, Object fromStatus, Object toStatus) {
        super(String.format("Invalid status transition for %s from '%s' to '%s'", entityName, fromStatus, toStatus));
    }
}
