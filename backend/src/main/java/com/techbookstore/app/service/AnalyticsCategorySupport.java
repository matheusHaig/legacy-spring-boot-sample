package com.techbookstore.app.service;

import com.techbookstore.app.entity.*;

final class AnalyticsCategorySupport {

    private AnalyticsCategorySupport() {}

    static String getCategoryName(String categoryCode) {
        // Mock implementation - replace with actual repository query
        switch (categoryCode) {
            case "JAVA": return "Java Programming";
            case "PYTHON": return "Python Programming";
            case "JAVASCRIPT": return "JavaScript Programming";
            default: return "Unknown Category";
        }
    }

    /**
     * Helper method to determine category code from book
     */
    static String determineCategoryCode(Book book) {
        // Mock implementation - in real system, extract from book categories
        if (book.getTitle().toLowerCase().contains("java")) {
            return "JAVA";
        } else if (book.getTitle().toLowerCase().contains("python")) {
            return "PYTHON";
        } else if (book.getTitle().toLowerCase().contains("javascript")) {
            return "JAVASCRIPT";
        } else {
            return "OTHER";
        }
    }
}
