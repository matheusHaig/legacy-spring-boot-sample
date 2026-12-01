package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.dto.OptimalStockDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for multi-objective constraint optimization
 * 多目的制約最適化サービス
 */
@Service
public class ConstraintOptimizationService {

    private static final Logger logger = LoggerFactory.getLogger(ConstraintOptimizationService.class);

    /**
     * Optimization constraints
     */

    /**
     * Optimization result
     */

    /**
     * Optimize book selection using multi-objective optimization
     * 多目的最適化による書籍選択最適化
     */
    public OptimizationResult optimizeBookSelection(List<OptimalStockDto> candidateBooks, 
                                                   OptimizationConstraints constraints) {
        if (candidateBooks == null) {
            candidateBooks = Collections.emptyList();
        }

        this.validateInputConstraints(constraints);

        logger.info("Starting constraint optimization for {} candidate books", candidateBooks.size());

        OptimizationResult result = new OptimizationResult();

        // Filter books that meet minimum criteria
        List<OptimalStockDto> viableBooks = candidateBooks.stream()
            .filter(this::isViableForOrdering)
            .collect(Collectors.toList());

        logger.info("Filtered to {} viable books for optimization", viableBooks.size());

        // Apply multi-objective optimization
        switch (constraints.getPriorityFocus()) {
            case "PROFIT":
                result = optimizeForProfit(viableBooks, constraints);
                break;
            case "CASH_FLOW":
                result = optimizeForCashFlow(viableBooks, constraints);
                break;
            case "RISK_MINIMIZATION":
                result = optimizeForRiskMinimization(viableBooks, constraints);
                break;
            default:
                result = optimizeForProfit(viableBooks, constraints);
                break;
        }

        // Calculate optimization score
        result.setOptimizationScore(calculateOptimizationScore(result, constraints));

        // Validate constraints
        validateConstraints(result, constraints);

        logger.info("Optimization completed. Selected {} books with total cost {}", 
                   result.getSelectedBooks().size(), result.getTotalCost());

        return result;
    }

    /**
     * Optimize for maximum profit
     */
    private OptimizationResult optimizeForProfit(List<OptimalStockDto> books, 
                                               OptimizationConstraints constraints) {
        // Sort by profit potential (profit per unit cost)
        List<OptimalStockDto> sortedBooks = books.stream()
            .sorted((a, b) -> {
                double profitRatioA = calculateProfitRatio(a);
                double profitRatioB = calculateProfitRatio(b);
                return Double.compare(profitRatioB, profitRatioA); // Descending
            })
            .collect(Collectors.toList());

        return selectBooksWithConstraints(sortedBooks, constraints, true);
    }

    private void validateInputConstraints(OptimizationConstraints constraints) {
        if (constraints == null
                || constraints.getMaxBudget() == null
                || constraints.getMaxItems() == null
                || constraints.getMaxWeight() == null
                || constraints.getMinProfitMargin() == null
                || constraints.getPriorityFocus() == null) {
            throw new IllegalArgumentException("Invalid optimization constraints");
        }
    }

    /**
     * Optimize for cash flow efficiency
     */
    private OptimizationResult optimizeForCashFlow(List<OptimalStockDto> books, 
                                                  OptimizationConstraints constraints) {
        // Sort by cash flow efficiency (revenue / cost ratio with urgency factor)
        List<OptimalStockDto> sortedBooks = books.stream()
            .sorted((a, b) -> {
                double cashFlowScoreA = calculateCashFlowScore(a);
                double cashFlowScoreB = calculateCashFlowScore(b);
                return Double.compare(cashFlowScoreB, cashFlowScoreA); // Descending
            })
            .collect(Collectors.toList());

        return selectBooksWithConstraints(sortedBooks, constraints, true);
    }

    /**
     * Optimize for risk minimization
     */
    private OptimizationResult optimizeForRiskMinimization(List<OptimalStockDto> books, 
                                                          OptimizationConstraints constraints) {
        // Sort by risk score (lower risk first)
        List<OptimalStockDto> sortedBooks = books.stream()
            .sorted((a, b) -> {
                double riskScoreA = calculateRiskScore(a);
                double riskScoreB = calculateRiskScore(b);
                return Double.compare(riskScoreA, riskScoreB); // Ascending (lower risk first)
            })
            .collect(Collectors.toList());

        return selectBooksWithConstraints(sortedBooks, constraints, true);
    }

    List<OptimalStockDto> selectForSuggestion(List<OptimalStockDto> candidates) {
        List<OptimalStockDto> sortedBooks = candidates.stream()
            .filter(book -> needsReplenishment(book.getStockStatus()))
            .sorted(Comparator.comparingDouble(this::suggestionPriority).reversed())
            .filter(book -> book.getEstimatedCost() != null)
            .toList();

        return selectBooksWithConstraints(sortedBooks, createDefaultConstraints(), false).getSelectedBooks();
    }

    private double suggestionPriority(OptimalStockDto book) {
        double urgency = "REORDER_NEEDED".equals(book.getStockStatus()) ? 1.0 : 0.7;
        BigDecimal revenue = book.getEstimatedRevenue();
        double revenueScore = revenue != null ? revenue.doubleValue() / 1000.0 : 0.0;
        return urgency * 100 + revenueScore;
    }

    /**
     * Select books while respecting all constraints
     */
    private OptimizationResult selectBooksWithConstraints(List<OptimalStockDto> sortedBooks,
                                                          OptimizationConstraints constraints,
                                                          boolean countCopies) {
        OptimizationResult result = new OptimizationResult();
        List<OptimalStockDto> selectedBooks = new ArrayList<>();
        
        BigDecimal totalCost = BigDecimal.ZERO;
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalItems = 0;
        int totalWeight = 0;

        for (OptimalStockDto book : sortedBooks) {
            BigDecimal bookCost = book.getEstimatedCost();
            int bookQuantity = countCopies && book.getRecommendedOrderQuantity() != null
                ? book.getRecommendedOrderQuantity() : 1;
            int bookWeight = countCopies ? estimateBookWeight(book) * bookQuantity : 0;
            BigDecimal nextCost = totalCost.add(bookCost);

            if (nextCost.compareTo(constraints.getMaxBudget()) <= 0 &&
                totalItems + bookQuantity <= constraints.getMaxItems() &&
                (!countCopies || totalWeight + bookWeight <= constraints.getMaxWeight())) {
                
                selectedBooks.add(book);
                totalCost = nextCost;
                if (countCopies) {
                    totalRevenue = totalRevenue.add(book.getEstimatedRevenue());
                }
                totalItems += bookQuantity;
                totalWeight += bookWeight;
            }
        }

        result.setSelectedBooks(selectedBooks);
        if (!countCopies) {
            return result;
        }

        result.setTotalCost(totalCost);
        result.setTotalRevenue(totalRevenue);
        result.setTotalProfit(totalRevenue.subtract(totalCost));
        result.setTotalItems(totalItems);

        // Add metrics
        result.getMetrics().totalWeight = totalWeight;

        result.getMetrics().utilizationRate = sortedBooks.isEmpty()
                ? 0.0
                : (double) selectedBooks.size() / sortedBooks.size();

        result.getMetrics().budgetUtilization =
                calculateBudgetUtilization(totalCost, constraints.getMaxBudget());    

        return result;
    }

    /**
     * Check if a book is viable for ordering
     */
    private boolean isViableForOrdering(OptimalStockDto book) {
        if (book == null
                || book.getEstimatedCost() == null
                || book.getEstimatedRevenue() == null) {
            return false;
        }
        // Must have a reorder recommendation or be understocked
        return needsReplenishment(book.getStockStatus()) ||
               (book.getRecommendedOrderQuantity() != null && book.getRecommendedOrderQuantity() > 0);
    }

    static boolean needsReplenishment(String stockStatus) {
        return "REORDER_NEEDED".equals(stockStatus) || "UNDERSTOCK".equals(stockStatus);
    }

    /**
     * Calculate profit ratio (profit per unit cost)
     */
    private double calculateProfitRatio(OptimalStockDto book) {
        if (book.getEstimatedCost() == null || book.getEstimatedRevenue() == null ||
            book.getEstimatedCost().compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        
        BigDecimal profit = book.getEstimatedRevenue().subtract(book.getEstimatedCost());
        return profit.divide(book.getEstimatedCost(), 4, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * Calculate cash flow score
     */
    private double calculateCashFlowScore(OptimalStockDto book) {
        double profitRatio = calculateProfitRatio(book);
        
        // Add urgency multiplier
        double urgencyMultiplier = 1.0;
        if ("REORDER_NEEDED".equals(book.getStockStatus())) {
            urgencyMultiplier = 2.0;
        } else if ("UNDERSTOCK".equals(book.getStockStatus())) {
            urgencyMultiplier = 1.5;
        }
        
        return profitRatio * urgencyMultiplier;
    }

    /**
     * Calculate risk score (lower is better)
     */
    private double calculateRiskScore(OptimalStockDto book) {
        double riskScore = 1.0;
        
        // Obsolescence risk
        if (book.getObsolescenceFactor() != null) {
            riskScore += (1.0 - book.getObsolescenceFactor().doubleValue());
        }
        
        // Seasonal risk (if it's off-season)
        if (book.getSeasonalityFactor() != null && 
            book.getSeasonalityFactor().compareTo(BigDecimal.valueOf(0.9)) < 0) {
            riskScore += 0.5;
        }
        
        // Stock level risk
        if ("REORDER_NEEDED".equals(book.getStockStatus())) {
            riskScore += 0.3; // Slight risk increase for critical stock
        }
        
        return riskScore;
    }

    /**
     * Estimate book weight in kg (simplified)
     */
    private int estimateBookWeight(OptimalStockDto book) {
        // Simplified weight estimation - in practice would use actual book data
        return 1; // Assume 1kg per book
    }

    /**
     * Calculate optimization score
     */
    private double calculateOptimizationScore(OptimizationResult result, OptimizationConstraints constraints) {
        if (result.getTotalRevenue().compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }
        
        // Base score: profit margin
        double profitMargin = result.getTotalProfit().divide(result.getTotalRevenue(), 4, RoundingMode.HALF_UP).doubleValue();
        double score = profitMargin * 100;
        
        // Bonus for constraint utilization
        double budgetUtilization = calculateBudgetUtilization(
                result.getTotalCost(), constraints.getMaxBudget()).doubleValue();
        score += budgetUtilization * 20; // Up to 20 points for efficient budget use
        
        // Penalty for constraint violations
        score -= result.getConstraintViolations().size() * 10;
        
        return Math.max(0, Math.min(100, score));
    }

    private BigDecimal calculateBudgetUtilization(
            BigDecimal totalCost, BigDecimal maxBudget) {

        if (maxBudget.signum() == 0) {
            return BigDecimal.ZERO.setScale(4);
        }

        return totalCost.divide(maxBudget, 4, RoundingMode.HALF_UP);
    }

    /**
     * Validate constraints and add violations to result
     */
    private void validateConstraints(OptimizationResult result, OptimizationConstraints constraints) {
        List<String> violations = new ArrayList<>();
        
        if (result.getTotalCost().compareTo(constraints.getMaxBudget()) > 0) {
            violations.add("Budget constraint exceeded");
        }
        
        if (result.getTotalItems() > constraints.getMaxItems()) {
            violations.add("Item count constraint exceeded");
        }
        
        if (result.getTotalRevenue().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal profitMargin = result.getTotalProfit().divide(result.getTotalRevenue(), 4, RoundingMode.HALF_UP);
            if (profitMargin.compareTo(constraints.getMinProfitMargin()) < 0) {
                violations.add("Minimum profit margin constraint not met");
            }
        }
        
        result.setConstraintViolations(violations);
    }

    /**
     * Create default optimization constraints
     */
    public OptimizationConstraints createDefaultConstraints() {
        return new OptimizationConstraints();
    }

    /**
     * Analyze constraint sensitivity
     */
   public OptimizationPayloads.ConstraintSensitivity analyzeConstraintSensitivity(
        List<OptimalStockDto> books,
        OptimizationConstraints baseConstraints) {

       this.validateInputConstraints(baseConstraints);

       OptimizationPayloads.ConstraintSensitivity analysis =
               new OptimizationPayloads.ConstraintSensitivity();

       // Test budget sensitivity
       OptimizationConstraints budgetTest = new OptimizationConstraints();
       budgetTest.setMaxBudget(baseConstraints.getMaxBudget().multiply(BigDecimal.valueOf(1.2)));
       budgetTest.setMaxItems(baseConstraints.getMaxItems());
       budgetTest.setPriorityFocus(baseConstraints.getPriorityFocus());

       OptimizationResult budgetResult = optimizeBookSelection(books, budgetTest);

       OptimizationPayloads.AnalyzeConstraintSensitivityBudgetSensitivity budgetSensitivity =
               new OptimizationPayloads.AnalyzeConstraintSensitivityBudgetSensitivity();

       OptimizationPayloads.AnalyzeConstraintSensitivityTwentyPercentIncrease twentyPercentIncrease =
               new OptimizationPayloads.AnalyzeConstraintSensitivityTwentyPercentIncrease();

       twentyPercentIncrease.additionalProfit = budgetResult.getTotalProfit().subtract(
               optimizeBookSelection(books, baseConstraints).getTotalProfit()
       );

       twentyPercentIncrease.additionalItems = budgetResult.getTotalItems() -
               optimizeBookSelection(books, baseConstraints).getTotalItems();

       budgetSensitivity.value20PercentIncrease = twentyPercentIncrease;
       analysis.budgetSensitivity = budgetSensitivity;

       return analysis;
   }
}
