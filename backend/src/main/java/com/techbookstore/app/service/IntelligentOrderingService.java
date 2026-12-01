package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for intelligent ordering strategies and optimization
 * インテリジェント発注戦略・最適化サービス
 */
@Service
@Transactional
public class IntelligentOrderingService {

    private static final Logger logger = LoggerFactory.getLogger(IntelligentOrderingService.class);

    private final OptimalStockCalculatorService optimalStockCalculatorService;

    private final ConstraintOptimizationService constraintOptimizationService;

    public IntelligentOrderingService(OptimalStockCalculatorService optimalStockCalculatorService,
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
     * Generate comprehensive order suggestions for multiple books
     * 複数書籍の包括的発注提案生成
     */
    public OrderSuggestionDto generateOrderSuggestions(List<Long> bookIds, String orderType) {
        logger.info("Generating order suggestions for {} books with type {}", bookIds.size(), orderType);
        
        // Get optimal stock information for all books
        List<OptimalStockDto> stockAnalysis = bookIds.stream()
            .map(optimalStockCalculatorService::calculateOptimalStock)
            .collect(Collectors.toList());
        
        // Generate suggestions based on order type
        OrderSuggestionDto suggestion;
        switch (orderType) {
            case "EMERGENCY":
                suggestion = generateEmergencyOrderSuggestion(stockAnalysis);
                break;
            case "STRATEGIC":
                suggestion = generateStrategicOrderSuggestion(stockAnalysis);
                break;
            case "SEASONAL":
                suggestion = generateSeasonalOrderSuggestion(stockAnalysis);
                break;
            case "OPTIMIZED":
                suggestion = generateOptimizedOrderSuggestion(stockAnalysis);
                break;
            default:
                suggestion = generateOptimizedOrderSuggestion(stockAnalysis);
                break;
        }
        
        // Add risk analysis
        suggestion.setRiskFactors(analyzeRiskFactors(stockAnalysis));
        
        // Add optimization recommendations
        suggestion.setOptimization(calculateOptimization(stockAnalysis));
        
        logger.info("Generated order suggestion with {} category suggestions", 
                   suggestion.getCategorySuggestions().size());
        
        return suggestion;
    }

    /**
     * Generate emergency order suggestion for immediate needs
     * 緊急発注提案生成
     */
    private OrderSuggestionDto generateEmergencyOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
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
        Map<String, List<OptimalStockDto>> categorizedBooks = categorizeBooks(emergencyBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions = 
            categorizedBooks.entrySet().stream()
                .map(entry -> createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "EMERGENCY"))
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
    private OrderSuggestionDto generateStrategicOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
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
        Map<String, List<OptimalStockDto>> categorizedBooks = categorizeBooks(strategicBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions = 
            categorizedBooks.entrySet().stream()
                .map(entry -> createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "STRATEGIC"))
                .collect(Collectors.toList());
        
        suggestion.setCategorySuggestions(categorySuggestions);
        suggestion.setPriority("MEDIUM");
        
        return suggestion;
    }

    /**
     * Generate seasonal order suggestion
     * 季節性発注提案生成
     */
    private OrderSuggestionDto generateSeasonalOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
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
        Map<String, List<OptimalStockDto>> categorizedBooks = categorizeBooks(seasonalBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions = 
            categorizedBooks.entrySet().stream()
                .map(entry -> createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "SEASONAL"))
                .collect(Collectors.toList());
        
        suggestion.setCategorySuggestions(categorySuggestions);
        suggestion.setPriority(SeasonalAnalysisService.orderingSeasonalPriority(now.getMonth()));
        
        return suggestion;
    }

    /**
     * Generate optimized order suggestion with constraint optimization
     * 制約最適化発注提案生成
     */
    private OrderSuggestionDto generateOptimizedOrderSuggestion(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto suggestion = new OrderSuggestionDto();
        suggestion.setSuggestionType("OPTIMIZED");
        suggestion.setSuggestionDate(LocalDate.now());
        
        // Apply multi-objective optimization
        List<OptimalStockDto> optimizedBooks = constraintOptimizationService.selectForSuggestion(stockAnalysis);
        
        suggestion.setTotalSuggestions(optimizedBooks.size());
        
        // Create category suggestions
        Map<String, List<OptimalStockDto>> categorizedBooks = categorizeBooks(optimizedBooks);
        List<OrderSuggestionDto.CategoryOrderSuggestion> categorySuggestions = 
            categorizedBooks.entrySet().stream()
                .map(entry -> createCategoryOrderSuggestion(entry.getKey(), entry.getValue(), "OPTIMIZED"))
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
     * Categorize books for ordering suggestions
     */
    private Map<String, List<OptimalStockDto>> categorizeBooks(List<OptimalStockDto> books) {
        // Simplified categorization - in practice would use book categories
        Map<String, List<OptimalStockDto>> categories = new HashMap<>();
        
        for (OptimalStockDto book : books) {
            String category = TechnologyClassification.orderingCategory(book.getBookTitle());
            categories.computeIfAbsent(category, k -> new ArrayList<>()).add(book);
        }
        
        return categories;
    }

    /**
     * Create category order suggestion
     */
    private OrderSuggestionDto.CategoryOrderSuggestion createCategoryOrderSuggestion(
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
        suggestion.setSeasonalFactor(getSeasonalFactorForCategory());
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
     * Analyze risk factors for the order
     */
    private List<OrderSuggestionDto.RiskFactor> analyzeRiskFactors(List<OptimalStockDto> stockAnalysis) {
        List<OrderSuggestionDto.RiskFactor> riskFactors = new ArrayList<>();
        
        // Budget risk
        BigDecimal totalCost = stockAnalysis.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .map(OptimalStockDto::getEstimatedCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        if (totalCost.compareTo(BigDecimal.valueOf(30000)) > 0) {
            OrderSuggestionDto.RiskFactor budgetRisk = new OrderSuggestionDto.RiskFactor();
            budgetRisk.setRiskType("CASH_FLOW");
            budgetRisk.setDescription("High total order cost");
            budgetRisk.setSeverity("HIGH");
            budgetRisk.setProbabilityPercentage(BigDecimal.valueOf(80));
            budgetRisk.setMitigation("Consider phased ordering or budget approval");
            riskFactors.add(budgetRisk);
        }
        
        // Obsolescence risk
        long oldBooks = stockAnalysis.stream()
            .filter(book -> book.getObsolescenceFactor() != null && 
                           book.getObsolescenceFactor().compareTo(BigDecimal.valueOf(0.8)) < 0)
            .count();
        
        if (oldBooks > 0) {
            OrderSuggestionDto.RiskFactor obsolescenceRisk = new OrderSuggestionDto.RiskFactor();
            obsolescenceRisk.setRiskType("TECH_OBSOLESCENCE");
            obsolescenceRisk.setDescription(String.format("%d books have high obsolescence risk", oldBooks));
            obsolescenceRisk.setSeverity("MEDIUM");
            obsolescenceRisk.setProbabilityPercentage(BigDecimal.valueOf(60));
            obsolescenceRisk.setMitigation("Reduce order quantities for older titles");
            riskFactors.add(obsolescenceRisk);
        }
        
        return riskFactors;
    }

    /**
     * Calculate optimization metrics
     */
    private OrderSuggestionDto.OrderOptimization calculateOptimization(List<OptimalStockDto> stockAnalysis) {
        OrderSuggestionDto.OrderOptimization optimization = new OrderSuggestionDto.OrderOptimization();
        
        BigDecimal totalCost = stockAnalysis.stream()
            .filter(book -> book.getEstimatedCost() != null)
            .map(OptimalStockDto::getEstimatedCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalRevenue = stockAnalysis.stream()
            .filter(book -> book.getEstimatedRevenue() != null)
            .map(OptimalStockDto::getEstimatedRevenue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        optimization.setSuggestedSpending(totalCost);
        optimization.setExpectedRevenue(totalRevenue);
        optimization.setExpectedProfit(totalRevenue.subtract(totalCost));
        
        // Cash flow impact
        if (totalCost.compareTo(BigDecimal.valueOf(20000)) > 0) {
            optimization.setCashFlowImpact("HIGH");
        } else if (totalCost.compareTo(BigDecimal.valueOf(10000)) > 0) {
            optimization.setCashFlowImpact("MEDIUM");
        } else {
            optimization.setCashFlowImpact("LOW");
        }
        
        // Risk level
        double profitMargin = totalRevenue.compareTo(BigDecimal.ZERO) > 0 ? 
            optimization.getExpectedProfit().divide(totalRevenue, 2, RoundingMode.HALF_UP).doubleValue() : 0.0;
        
        if (profitMargin > 0.3) {
            optimization.setRiskLevel("LOW");
        } else if (profitMargin > 0.15) {
            optimization.setRiskLevel("MEDIUM");
        } else {
            optimization.setRiskLevel("HIGH");
        }
        
        // Optimization recommendations
        List<String> recommendations = new ArrayList<>();
        recommendations.add("Consider volume discounts for large orders");
        if (optimization.getRiskLevel().equals("HIGH")) {
            recommendations.add("Review profit margins and consider alternative suppliers");
        }
        optimization.setOptimizationRecommendations(recommendations);
        
        return optimization;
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
    private String getSeasonalFactorForCategory() {
        String priority = SeasonalAnalysisService.orderingSeasonalPriority(LocalDate.now().getMonth());
        return "LOW".equals(priority) ? "NORMAL" : priority;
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