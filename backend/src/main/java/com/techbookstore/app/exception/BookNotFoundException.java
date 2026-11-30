package com.techbookstore.app.exception;

/**
 * Exception thrown when a book is not found.
 */
public class BookNotFoundException extends ResourceNotFoundException {
    
    public BookNotFoundException(String message) {
        super("BOOK_NOT_FOUND", message);
    }
    
    public BookNotFoundException(Long bookId) {
        this("Book not found with ID: " + bookId);
    }
}
