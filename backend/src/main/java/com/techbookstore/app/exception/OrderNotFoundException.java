package com.techbookstore.app.exception;

/**
 * Exception thrown when an order is not found.
 */
public class OrderNotFoundException extends ResourceNotFoundException {
    
    public OrderNotFoundException(String message) {
        super("ORDER_NOT_FOUND", message);
    }
    
    public OrderNotFoundException(Long orderId) {
        this("Order not found with ID: " + orderId);
    }
    
    public OrderNotFoundException(String field, Object value) {
        this(String.format("Order not found with %s: %s", field, value));
    }
}
