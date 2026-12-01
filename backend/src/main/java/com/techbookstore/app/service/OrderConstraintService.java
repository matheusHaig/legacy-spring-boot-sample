package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class OrderConstraintService {

    private final OptimalStockCalculatorService optimalStockCalculatorService;
    private final ConstraintOptimizationService constraintOptimizationService;

    public OrderConstraintService(
            OptimalStockCalculatorService optimalStockCalculatorService,
            ConstraintOptimizationService constraintOptimizationService) {
        this.optimalStockCalculatorService = optimalStockCalculatorService;
        this.constraintOptimizationService = constraintOptimizationService;
    }

    @Transactional(readOnly = true)
    public OptimizationPayloads.ConstraintAnalysis getConstraintAnalysis() {
        List<OptimalStockDto> allBooksNeedingReorder = optimalStockCalculatorService.getBooksNeedingReorder();

        // Calculate summary statistics
        int totalBooksNeedingReorder = allBooksNeedingReorder.size();
        double totalEstimatedCost = allBooksNeedingReorder.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .mapToDouble(book -> book.getEstimatedCost().doubleValue())
            .sum();

        double totalEstimatedRevenue = allBooksNeedingReorder.stream()
            .filter(book -> book.getEstimatedRevenue() != null)
            .mapToDouble(book -> book.getEstimatedRevenue().doubleValue())
            .sum();

        // Count by status
        long reorderNeeded = allBooksNeedingReorder.stream()
            .filter(book -> "REORDER_NEEDED".equals(book.getStockStatus()))
            .count();

        long understock = allBooksNeedingReorder.stream()
            .filter(book -> "UNDERSTOCK".equals(book.getStockStatus()))
            .count();

        OptimizationPayloads.ConstraintAnalysis analysis = new OptimizationPayloads.ConstraintAnalysis();
        analysis.totalBooksNeedingReorder = totalBooksNeedingReorder;
        analysis.totalEstimatedCost = totalEstimatedCost;
        analysis.totalEstimatedRevenue = totalEstimatedRevenue;
        analysis.estimatedProfit = totalEstimatedRevenue - totalEstimatedCost;

        Map<String, Long> statusBreakdown = new HashMap<>();
        statusBreakdown.put("reorderNeeded", reorderNeeded);
        statusBreakdown.put("understock", understock);
        analysis.statusBreakdown = statusBreakdown;

        analysis.recommendations = generateRecommendations(allBooksNeedingReorder);

        return analysis;
    }

    private List<String> generateRecommendations(List<OptimalStockDto> booksNeedingReorder) {
        List<String> recommendations = new java.util.ArrayList<>();

        if (booksNeedingReorder.isEmpty()) {
            recommendations.add("All books are optimally stocked");
            return recommendations;
        }

        // Priority recommendations
        long criticalBooks = booksNeedingReorder.stream()
            .filter(book -> "REORDER_NEEDED".equals(book.getStockStatus()))
            .count();

        if (criticalBooks > 0) {
            recommendations.add(String.format("Immediate action required: %d books need reordering", criticalBooks));
        }

        // Budget recommendations
        double totalCost = booksNeedingReorder.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .mapToDouble(book -> book.getEstimatedCost().doubleValue())
            .sum();

        if (totalCost > 10000) {
            recommendations.add("Consider prioritizing high-value or fast-moving items due to high total cost");
        }

        // Seasonal recommendations
        java.time.LocalDate now = java.time.LocalDate.now();
        if (now.getMonthValue() >= 8 && now.getMonthValue() <= 10) {
            recommendations.add("Consider increasing orders due to back-to-school season");
        } else if (now.getMonthValue() == 12 || now.getMonthValue() == 1) {
            recommendations.add("Review year-end inventory levels and New Year learning trends");
        }

        return recommendations;
    }

    @Transactional(readOnly = true)
    public OptimizationResult optimizeWithConstraints(ConstraintOptimizationRequest request) {

        List<Long> bookIds = request.bookIds;

        // Get stock analysis for books
        List<OptimalStockDto> candidateBooks = optimalStockCalculatorService.calculateOptimalStocks(bookIds);

        // Create constraints
        OptimizationConstraints constraints =
            constraintOptimizationService.createDefaultConstraints();

        // Apply any custom constraints from request
        if (request.maxBudget != null) {
            constraints.setMaxBudget(request.maxBudget);
        }
        if (request.maxItems != null) {
            constraints.setMaxItems(request.maxItems);
        }
        if (request.priorityFocus != null) {
            constraints.setPriorityFocus(request.priorityFocus);
        }

        OptimizationResult result =
            constraintOptimizationService.optimizeBookSelection(candidateBooks, constraints);

        return result;
    }

    /**
     * Apply constraint optimization to book list
     */
    List<OptimalStockDto> applyConstraintOptimization(List<OptimalStockDto> stockAnalysis) {
        return constraintOptimizationService.selectForSuggestion(stockAnalysis);
    }
}
