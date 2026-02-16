package com.airpool.exception;

/**
 * Thrown when a ride assignment fails due to constraints.
 */
public class RideAssignmentException extends RuntimeException {
    public RideAssignmentException(String message) {
        super(message);
    }
    
    public RideAssignmentException(String message, Throwable cause) {
        super(message, cause);
    }
}
