package com.techbookstore.app.exception;

public class TechCategoryNotFoundException extends ResourceNotFoundException {
    public TechCategoryNotFoundException(String categoryCode) {
        super("TECH_CATEGORY_NOT_FOUND", "Tech category not found: " + categoryCode);
    }
}
