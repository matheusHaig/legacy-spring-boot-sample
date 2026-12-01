package com.techbookstore.app.service;

import com.techbookstore.app.entity.Book;

final class AnalyticsCategorySupport {

    private AnalyticsCategorySupport() {}

    static String getCategoryName(String categoryCode) {
        return TechnologyClassification.analyticsCategoryName(categoryCode);
    }

    static String determineCategoryCode(Book book) {
        return TechnologyClassification.analyticsCategory(book.getTitle());
    }
}
