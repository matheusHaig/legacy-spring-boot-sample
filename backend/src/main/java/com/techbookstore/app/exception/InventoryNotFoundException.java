package com.techbookstore.app.exception;

/**
 * Exception thrown when inventory is not found for a book.
 */
public class InventoryNotFoundException extends ResourceNotFoundException {
    
    public InventoryNotFoundException(String message) {
        super("INVENTORY_NOT_FOUND", message);
    }
    
    public InventoryNotFoundException(Long bookId) {
        this("Inventory not found for book ID: " + bookId);
    }
}
