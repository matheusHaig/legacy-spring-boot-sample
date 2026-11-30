package com.techbookstore.app.exception;

/**
 * Exception thrown when a customer is not found.
 */
public class CustomerNotFoundException extends ResourceNotFoundException {
    
    public CustomerNotFoundException(String message) {
        super("CUSTOMER_NOT_FOUND", message);
    }
    
    public CustomerNotFoundException(Long customerId) {
        this("Customer not found with ID: " + customerId);
    }
    
    public CustomerNotFoundException(String field, Object value) {
        this(String.format("Customer not found with %s: %s", field, value));
    }
}
