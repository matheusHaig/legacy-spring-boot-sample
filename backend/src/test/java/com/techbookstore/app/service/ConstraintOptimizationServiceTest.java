package com.techbookstore.app.service;

import com.techbookstore.app.dto.OptimalStockDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConstraintOptimizationServiceTest {
    private final ConstraintOptimizationService service = new ConstraintOptimizationService();

    @Test
    void suggestionsSkipOverBudgetCandidatesAndKeepTieOrderAndExactBudget() {
        var overBudget = candidate("REORDER_NEEDED", "50000.01", "50000", 1);
        var firstTie = candidate("REORDER_NEEDED", "30000", null, 101);
        var secondTie = candidate("REORDER_NEEDED", "20000", null, 101);
        var noCost = candidate("REORDER_NEEDED", null, "50000", 1);
        var cheaperButLater = candidate("UNDERSTOCK", "1", "1", 1);
        var recommendedButInStock = candidate("OPTIMAL", "0", "50000", 1);

        assertEquals(List.of(firstTie, secondTie), service.selectForSuggestion(List.of(
            overBudget, firstTie, secondTie, noCost, cheaperButLater, recommendedButInStock)));
    }

    @Test
    void suggestionsCountEntriesWhileExplicitOptimizationCountsCopies() {
        var candidate = candidate("UNDERSTOCK", "1", "2", 60);
        var candidates = Collections.nCopies(101, candidate);

        assertEquals(100, service.selectForSuggestion(candidates).size());
        var optimized = service.optimizeBookSelection(candidates, service.createDefaultConstraints());
        assertEquals(List.of(candidate), optimized.getSelectedBooks());
        assertEquals(60, optimized.getTotalItems());
        assertEquals(60, optimized.getMetrics().totalWeight);
    }

    @Test
    void explicitOptimizationAllowsPositiveRecommendationsAndReportsMarginAfterSelection() {
        var overWeight = candidate("REORDER_NEEDED", "1", "100", 3);
        var noRevenue = candidate("UNDERSTOCK", "1", null, 1);
        var recommendedButInStock = candidate("OPTIMAL", "9", "10", 2);
        var constraints = service.createDefaultConstraints();
        constraints.setMaxBudget(new BigDecimal("9"));
        constraints.setMaxWeight(2);

        var optimized = service.optimizeBookSelection(
            List.of(overWeight, noRevenue, recommendedButInStock), constraints);

        assertEquals(List.of(recommendedButInStock), optimized.getSelectedBooks());
        assertEquals(List.of("Minimum profit margin constraint not met"), optimized.getConstraintViolations());
    }

    private OptimalStockDto candidate(String status, String cost, String revenue, int quantity) {
        var stock = new OptimalStockDto();
        stock.setStockStatus(status);
        stock.setEstimatedCost(cost == null ? null : new BigDecimal(cost));
        stock.setEstimatedRevenue(revenue == null ? null : new BigDecimal(revenue));
        stock.setRecommendedOrderQuantity(quantity);
        return stock;
    }
}
