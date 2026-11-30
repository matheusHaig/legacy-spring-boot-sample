package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderCategoryService {

    /**
     * Categorize books for ordering suggestions
     */
    Map<String, List<OptimalStockDto>> categorizeBooks(List<OptimalStockDto> books) {
        // Simplified categorization - in practice would use book categories
        Map<String, List<OptimalStockDto>> categories = new HashMap<>();

        for (OptimalStockDto book : books) {
            String category = determineCategory(book);
            categories.computeIfAbsent(category, k -> new ArrayList<>()).add(book);
        }

        return categories;
    }

    /**
     * Determine category for a book (simplified)
     */
    private String determineCategory(OptimalStockDto book) {
        // Simplified logic - in practice would check actual book categories
        if (book.getBookTitle().toLowerCase().contains("java")) return "JAVA";
        if (book.getBookTitle().toLowerCase().contains("python")) return "PYTHON";
        if (book.getBookTitle().toLowerCase().contains("ai") ||
            book.getBookTitle().toLowerCase().contains("machine learning")) return "AI_ML";
        if (book.getBookTitle().toLowerCase().contains("database")) return "DATABASE";
        if (book.getBookTitle().toLowerCase().contains("cloud")) return "CLOUD";
        return "GENERAL";
    }

    /**
     * Create category order suggestion
     */
    OrderSuggestionDto.CategoryOrderSuggestion createCategoryOrderSuggestion(
            String category, List<OptimalStockDto> books, String orderType) {

        OrderSuggestionDto.CategoryOrderSuggestion suggestion = new OrderSuggestionDto.CategoryOrderSuggestion();
        suggestion.setCategoryCode(category);
        suggestion.setCategoryName(category);
        suggestion.setItemCount(books.size());

        // Calculate totals
        BigDecimal totalCost = books.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .map(OptimalStockDto::getEstimatedCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        suggestion.setTotalOrderValue(totalCost);
        suggestion.setTrend(determineCategoryTrend(category));
        suggestion.setSeasonalFactor(getSeasonalFactorForCategory(category));
        suggestion.setStrategicRecommendation(generateCategoryReason(category, books, orderType));

        // Set top books
        List<String> topBookTitles = books.stream()
            .limit(3)
            .map(OptimalStockDto::getBookTitle)
            .collect(Collectors.toList());
        suggestion.setTopBooks(topBookTitles);

        return suggestion;
    }

    /**
     * Calculate priority for a category
     */
    private String calculateCategoryPriority(String category, List<OptimalStockDto> books, String orderType) {
        long criticalBooks = books.stream()
            .filter(book -> "REORDER_NEEDED".equals(book.getStockStatus()))
            .count();

        if (criticalBooks > books.size() * 0.5) {
            return "HIGH";
        } else if ("EMERGENCY".equals(orderType)) {
            return "HIGH";
        } else if ("AI_ML".equals(category) || "CLOUD".equals(category)) {
            return "MEDIUM"; // Trending categories
        } else {
            return "LOW";
        }
    }

    /**
     * Generate reason for category suggestion
     */
    private String generateCategoryReason(String category, List<OptimalStockDto> books, String orderType) {
        long reorderNeeded = books.stream()
            .filter(book -> "REORDER_NEEDED".equals(book.getStockStatus()))
            .count();

        if (reorderNeeded > 0) {
            return String.format("%d books need immediate reordering", reorderNeeded);
        }

        switch (orderType) {
            case "STRATEGIC":
                return "Strategic stocking based on tech trends";
            case "SEASONAL":
                return "Seasonal demand adjustment";
            case "OPTIMIZED":
                return "Optimized ordering for cost efficiency";
            default:
                return "Inventory replenishment";
        }
    }

    /**
     * Determine category trend
     */
    private String determineCategoryTrend(String category) {
        // Simplified trend determination - in practice would use TechTrendAnalysisService
        switch (category) {
            case "AI_ML":
            case "CLOUD":
                return "RISING";
            case "JAVA":
            case "PYTHON":
                return "STABLE";
            default:
                return "STABLE";
        }
    }

    /**
     * Get seasonal factor for category
     */
    private String getSeasonalFactorForCategory(String category) {
        Month currentMonth = LocalDate.now().getMonth();
        switch (currentMonth) {
            case SEPTEMBER:
            case OCTOBER:
            case NOVEMBER:
                return "HIGH";
            case JANUARY:
            case FEBRUARY:
                return "MEDIUM";
            default:
                return "NORMAL";
        }
    }
}
