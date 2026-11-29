package com.techbookstore.app.controller;

import org.springframework.data.domain.Sort;

import java.util.Set;

final class SortValidation {
    private SortValidation() {
    }

    static Sort by(String field, String direction, Set<String> allowedFields) {
        if (!allowedFields.contains(field)) {
            throw new IllegalArgumentException("Unsupported sort field");
        }
        if (!"asc".equalsIgnoreCase(direction) && !"desc".equalsIgnoreCase(direction)) {
            throw new IllegalArgumentException("Sort direction must be asc or desc");
        }
        return Sort.by(Sort.Direction.fromString(direction), field);
    }
}
