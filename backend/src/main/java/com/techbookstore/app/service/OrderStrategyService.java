package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderStrategyService {

    private final OrderConstraintService orderConstraintService;
    private final OrderCategoryService orderCategoryService;

    public OrderStrategyService(
            OrderConstraintService orderConstraintService,
            OrderCategoryService orderCategoryService) {
        this.orderConstraintService = orderConstraintService;
        this.orderCategoryService = orderCategoryService;
    }

    /**
     * Generate emergency order suggestion for immediate needs
     * 緊急発注提案生成
     */
    OrderSuggestionDto generateEmergencyOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto suggestion = new OrderSuggestionDto();
        suggestion.setSuggestionType("EMERGENCY");
        suggestion.setSuggestionDate(LocalDate.now());

        // Filter books that need immediate reordering
        List<OptimalStockDto> emergencyBooks = stockAnalysis.stream()
            .filter(stock -> "REORDER_NEEDED".equals(stock.getStockStatus()))
            .sorted((a, b) -> Integer.compare(a.getCurrentStock(), b.getCurrentStock())) // Most critical first
            .collect(Collectors.toList());

        suggestion.setTotalSuggestions(emergencyBooks.size());

        // Create category suggestions
        Map<String, List<OptimalStockDto>> categorizedBooks = orderCategoryService.categorizeBooks(emergencyBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions =
            categorizedBooks.entrySet().stream()
                .map(entry -> orderCategoryService.createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "EMERGENCY"))
                .collect(Collectors.toList());

        suggestion.setCategorySuggestions(categorySuggestions);

        // Calculate totals
        BigDecimal totalCost = emergencyBooks.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .map(OptimalStockDto::getEstimatedCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        suggestion.setTotalOrderValue(totalCost);
        suggestion.setPriority("HIGH");

        return suggestion;
    }

    /**
     * Generate strategic order suggestion based on tech trends
     * 技術トレンド連動戦略的発注提案生成
     */
    OrderSuggestionDto generateStrategicOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto suggestion = new OrderSuggestionDto();
        suggestion.setSuggestionType("STRATEGIC");
        suggestion.setSuggestionDate(LocalDate.now());

        // Include books that are understock or could benefit from strategic ordering
        List<OptimalStockDto> strategicBooks = stockAnalysis.stream()
            .filter(stock -> ConstraintOptimizationService.needsReplenishment(stock.getStockStatus()) ||
                           hasHighTechTrendPotential(stock))
            .collect(Collectors.toList());

        suggestion.setTotalSuggestions(strategicBooks.size());

        // Create category suggestions with trend analysis
        Map<String, List<OptimalStockDto>> categorizedBooks = orderCategoryService.categorizeBooks(strategicBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions =
            categorizedBooks.entrySet().stream()
                .map(entry -> orderCategoryService.createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "STRATEGIC"))
                .collect(Collectors.toList());

        suggestion.setCategorySuggestions(categorySuggestions);
        suggestion.setPriority("MEDIUM");

        return suggestion;
    }

    /**
     * Generate seasonal order suggestion
     * 季節性発注提案生成
     */
    OrderSuggestionDto generateSeasonalOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto suggestion = new OrderSuggestionDto();
        suggestion.setSuggestionType("SEASONAL");
        suggestion.setSuggestionDate(LocalDate.now());

        // Apply seasonal adjustments
        LocalDate now = LocalDate.now();
        List<OptimalStockDto> seasonalBooks = stockAnalysis.stream()
            .map(stock -> applySeasonalAdjustment(stock, now))
            .filter(stock -> stock.getRecommendedOrderQuantity() != null &&
                           stock.getRecommendedOrderQuantity() > 0)
            .collect(Collectors.toList());

        suggestion.setTotalSuggestions(seasonalBooks.size());

        // Create category suggestions
        Map<String, List<OptimalStockDto>> categorizedBooks = orderCategoryService.categorizeBooks(seasonalBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions =
            categorizedBooks.entrySet().stream()
                .map(entry -> orderCategoryService.createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "SEASONAL"))
                .collect(Collectors.toList());

        suggestion.setCategorySuggestions(categorySuggestions);
        suggestion.setPriority(SeasonalAnalysisService.orderingSeasonalPriority(now.getMonth()));

        return suggestion;
    }

    /**
     * Generate optimized order suggestion with constraint optimization
     * 制約最適化発注提案生成
     */
    OrderSuggestionDto generateOptimizedOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto suggestion = new OrderSuggestionDto();
        suggestion.setSuggestionType("OPTIMIZED");
        suggestion.setSuggestionDate(LocalDate.now());

        // Apply multi-objective optimization
        List<OptimalStockDto> optimizedBooks = orderConstraintService.applyConstraintOptimization(stockAnalysis);

        suggestion.setTotalSuggestions(optimizedBooks.size());

        // Create category suggestions
        Map<String, List<OptimalStockDto>> categorizedBooks = orderCategoryService.categorizeBooks(optimizedBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions =
            categorizedBooks.entrySet().stream()
                .map(entry -> orderCategoryService.createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "OPTIMIZED"))
                .collect(Collectors.toList());

        suggestion.setCategorySuggestions(categorySuggestions);
        suggestion.setPriority("MEDIUM");

        return suggestion;
    }

    /**
     * Check if a book has high tech trend potential
     */
    private boolean hasHighTechTrendPotential(OptimalStockDto stock) {
        // Simplified check - in practice would use TechTrendAnalysisService
        return stock.getTrendFactor() != null &&
               stock.getTrendFactor().compareTo(BigDecimal.valueOf(1.1)) >= 0;
    }

    /**
     * Apply seasonal adjustment to stock recommendation
     */
    private OptimalStockDto applySeasonalAdjustment(OptimalStockDto stock, LocalDate date) {
        Month month = date.getMonth();
        BigDecimal seasonalMultiplier = SeasonalAnalysisService.orderingMultiplier(month);

        if (stock.getRecommendedOrderQuantity() == null) {
            // Calculate base recommendation if none exists
            int baseRecommendation = Math.max(0, stock.getOptimalStockLevel() - stock.getCurrentStock());
            stock.setRecommendedOrderQuantity(baseRecommendation);
        }

        // Apply seasonal adjustment
        int adjustedQuantity = BigDecimal.valueOf(stock.getRecommendedOrderQuantity())
            .multiply(seasonalMultiplier)
            .setScale(0, RoundingMode.HALF_UP)
            .intValue();

        stock.setRecommendedOrderQuantity(Math.max(0, adjustedQuantity));

        return stock;
    }

    /**
     * Calculate optimal delivery date for seasonal orders
     */
    private LocalDate calculateSeasonalDeliveryDate(LocalDate orderDate) {
        Month month = orderDate.getMonth();
        switch (month) {
            case AUGUST:
                return LocalDate.of(orderDate.getYear(), 9, 1); // Before school starts
            case DECEMBER:
                return LocalDate.of(orderDate.getYear() + 1, 1, 5); // After New Year
            default:
                return orderDate.plusWeeks(2);
        }
    }
}
