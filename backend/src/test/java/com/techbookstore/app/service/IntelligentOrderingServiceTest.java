package com.techbookstore.app.service;

import com.techbookstore.app.dto.OptimalStockDto;
import com.techbookstore.app.dto.OrderSuggestionDto;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.OptimalStockSettingsRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IntelligentOrderingServiceTest {

    @Mock private OptimalStockCalculatorService optimalStockCalculatorService;
    @Mock private DemandForecastService demandForecastService;
    @Mock private TechTrendAnalysisService techTrendAnalysisService;
    @Mock private SeasonalAnalysisService seasonalAnalysisService;
    @Mock private BookRepository bookRepository;
    @Mock private OptimalStockSettingsRepository optimalStockSettingsRepository;
    @Mock private ConstraintOptimizationService constraints;
    private IntelligentOrderingService intelligentOrderingService;

    private OrderConstraintService orderConstraintService;

    @org.junit.jupiter.api.BeforeEach
    void setUpOrdering() {
        orderConstraintService = new OrderConstraintService(optimalStockCalculatorService, constraints);
        intelligentOrderingService = new IntelligentOrderingService(optimalStockCalculatorService,
            new OrderStrategyService(orderConstraintService, new OrderCategoryService()), new OrderEvaluationService());
    }

    @ParameterizedTest
    @CsvSource({"5, 20, 5", ", 20, 5"})
    void shouldApplyCurrentSeasonalMultiplier_whenGeneratingSuggestions(
            Integer recommended, int optimal, int current) {
        OptimalStockDto stock = new OptimalStockDto();
        stock.setBookTitle("Java");
        stock.setStockStatus("REORDER_NEEDED");
        stock.setCurrentStock(current);
        stock.setOptimalStockLevel(optimal);
        stock.setRecommendedOrderQuantity(recommended);
        when(optimalStockCalculatorService.calculateOptimalStock(1L)).thenReturn(stock);

        OrderSuggestionDto suggestion = intelligentOrderingService.generateOrderSuggestions(
            Collections.singletonList(1L), "SEASONAL");

        String[] multipliers = {"1.1", "1.1", "1.3", "1.3", "0.9", "0.9",
            "1.1", "1.1", "1.4", "1.4", "1.4", "1.0"};
        BigDecimal multiplier = new BigDecimal(multipliers[suggestion.getSuggestionDate().getMonthValue() - 1]);
        int base = recommended != null ? recommended : optimal - current;
        int expected = BigDecimal.valueOf(base).multiply(multiplier).setScale(0, RoundingMode.HALF_UP).intValue();
        assertEquals(expected, stock.getRecommendedOrderQuantity());
        assertEquals(1, suggestion.getTotalSuggestions());
    }

    @org.junit.jupiter.api.Test
    void constraintSummaryPreservesDoubleTotalsStatusesAndNullEstimates() {
        var first = stock("REORDER_NEEDED", "0.10", "0.40");
        var second = stock("UNDERSTOCK", "0.20", null);
        var third = stock("OTHER", null, "0.50");
        when(optimalStockCalculatorService.getBooksNeedingReorder()).thenReturn(java.util.List.of(first, second, third));
        var result = orderConstraintService.getConstraintAnalysis();
        assertEquals(3, result.totalBooksNeedingReorder);
        assertEquals(0.10 + 0.20, result.totalEstimatedCost);
        assertEquals(0.40 + 0.50, result.totalEstimatedRevenue);
        assertEquals(result.totalEstimatedRevenue - result.totalEstimatedCost, result.estimatedProfit);
        assertEquals(java.util.Map.of("reorderNeeded", 1L, "understock", 1L), result.statusBreakdown);
        assertTrue(result.recommendations.contains("Immediate action required: 1 books need reordering"));
    }

    @org.junit.jupiter.api.Test
    void emptySummaryHasZeroTotalsAndOnlyOptimallyStockedRecommendation() {
        when(optimalStockCalculatorService.getBooksNeedingReorder()).thenReturn(java.util.List.of());
        var result = orderConstraintService.getConstraintAnalysis();
        assertEquals(0, result.totalBooksNeedingReorder);
        assertEquals(0.0, result.totalEstimatedCost);
        assertEquals(0.0, result.totalEstimatedRevenue);
        assertEquals(0.0, result.estimatedProfit);
        assertEquals(java.util.Map.of("reorderNeeded", 0L, "understock", 0L), result.statusBreakdown);
        assertEquals(java.util.List.of("All books are optimally stocked"), result.recommendations);
    }

    @ParameterizedTest
    @CsvSource({"10000.00,false", "10000.01,true"})
    void budgetRecommendationKeepsStrictThreshold(String cost, boolean expected) {
        when(optimalStockCalculatorService.getBooksNeedingReorder())
            .thenReturn(java.util.List.of(stock("UNDERSTOCK", cost, null)));
        var recommendations = orderConstraintService.getConstraintAnalysis().recommendations;
        assertEquals(expected, recommendations.contains(
            "Consider prioritizing high-value or fast-moving items due to high total cost"));
        assertFalse(recommendations.stream().anyMatch(r -> r.startsWith("Immediate action")));
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {1,2,3,4,5,6,7,8,9,10,11,12})
    void seasonalRecommendationsKeepOriginalMonthBoundaries(int month) {
        var date = java.time.LocalDate.of(2026, month, 15);
        when(optimalStockCalculatorService.getBooksNeedingReorder())
            .thenReturn(java.util.List.of(stock("UNDERSTOCK", null, null)));
        try (var dates = org.mockito.Mockito.mockStatic(java.time.LocalDate.class, org.mockito.Mockito.CALLS_REAL_METHODS)) {
            dates.when(java.time.LocalDate::now).thenReturn(date);
            var recommendations = orderConstraintService.getConstraintAnalysis().recommendations;
            var expected = month >= 8 && month <= 10
                ? java.util.List.of("Consider increasing orders due to back-to-school season")
                : month == 12 || month == 1
                    ? java.util.List.of("Review year-end inventory levels and New Year learning trends")
                    : java.util.List.of();
            assertEquals(expected, recommendations);
        }
    }

    @org.junit.jupiter.api.Test
    void customOptimizationPreservesDecimalBudgetAndDelegatesSelection() {
        var request = new com.techbookstore.app.dto.ConstraintOptimizationRequest();
        request.bookIds = java.util.List.of(1L, 2L);
        request.maxBudget = new BigDecimal("123456789.123456789");
        request.maxItems = 5;
        request.priorityFocus = "CASH_FLOW";
        var candidates = java.util.List.of(stock("REORDER_NEEDED", "10", "20"));
        var defaults = new com.techbookstore.app.dto.OptimizationConstraints();
        var expected = new com.techbookstore.app.dto.OptimizationResult();
        when(optimalStockCalculatorService.calculateOptimalStocks(request.bookIds)).thenReturn(candidates);
        when(constraints.createDefaultConstraints()).thenReturn(defaults);
        when(constraints.optimizeBookSelection(candidates, defaults)).thenReturn(expected);
        assertSame(expected, orderConstraintService.optimizeWithConstraints(request));
        assertEquals(request.maxBudget, defaults.getMaxBudget());
        assertEquals(5, defaults.getMaxItems());
        assertEquals("CASH_FLOW", defaults.getPriorityFocus());
        assertEquals(1000, defaults.getMaxWeight());
        assertEquals(new BigDecimal("0.15"), defaults.getMinProfitMargin());
        org.mockito.Mockito.verify(constraints).optimizeBookSelection(candidates, defaults);
    }

    @org.junit.jupiter.api.Test
    void absentOptimizationOverridesKeepAllDefaults() {
        var request = new com.techbookstore.app.dto.ConstraintOptimizationRequest();
        request.bookIds = java.util.List.of(1L);
        var candidates = java.util.List.of(stock("REORDER_NEEDED", "10", "20"));
        var defaults = new com.techbookstore.app.dto.OptimizationConstraints();
        when(optimalStockCalculatorService.calculateOptimalStocks(request.bookIds)).thenReturn(candidates);
        when(constraints.createDefaultConstraints()).thenReturn(defaults);
        orderConstraintService.optimizeWithConstraints(request);
        var original = new com.techbookstore.app.dto.OptimizationConstraints();
        assertEquals(original.getMaxBudget(), defaults.getMaxBudget());
        assertEquals(original.getMaxItems(), defaults.getMaxItems());
        assertEquals(original.getMaxWeight(), defaults.getMaxWeight());
        assertEquals(original.getMinProfitMargin(), defaults.getMinProfitMargin());
        assertEquals(original.getPriorityFocus(), defaults.getPriorityFocus());
        org.mockito.Mockito.verify(constraints).optimizeBookSelection(candidates, defaults);
    }

    private OptimalStockDto stock(String status, String cost, String revenue) {
        var stock = new OptimalStockDto();
        stock.setStockStatus(status);
        stock.setEstimatedCost(cost == null ? null : new BigDecimal(cost));
        stock.setEstimatedRevenue(revenue == null ? null : new BigDecimal(revenue));
        return stock;
    }
}
