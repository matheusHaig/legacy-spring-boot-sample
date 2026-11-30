package com.techbookstore.app.exception;

public class TechCategoryNotFoundException extends RuntimeException {
    public TechCategoryNotFoundException(String categoryCode) {
        super("Tech category not found: " + categoryCode);
    }
}
