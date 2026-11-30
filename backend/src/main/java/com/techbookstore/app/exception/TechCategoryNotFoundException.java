package com.techbookstore.app.exception;

public class TechCategoryNotFoundException extends ResourceNotFoundException {
    public TechCategoryNotFoundException(String categoryCode) {
        super("Tech category not found: " + categoryCode);
    }
}
