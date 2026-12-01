package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.techbookstore.app.service.AnalyticsCategorySupport.getCategoryName;

@Service
@Transactional(readOnly = true)
public class DemandPlanningAnalysisService {

    private static final Logger logger = LoggerFactory.getLogger(DemandPlanningAnalysisService.class);

    /**
     * Predict demand using moving average and seasonal factors - 需要予測
     */
    public PredictionDto predictDemand(String timeHorizon, String categoryCode, String algorithm) {
        logger.info("Predicting demand with horizon: {}, category: {}, algorithm: {}",
                   timeHorizon, categoryCode, algorithm);

        LocalDate predictionDate = LocalDate.now();
        PredictionDto prediction = new PredictionDto(predictionDate, "DEMAND", timeHorizon,
                                                   calculatePredictionAccuracy(algorithm));

        prediction.setAlgorithm(algorithm);

        // Generate demand predictions
        prediction.setDemandPredictions(generateDemandPredictions(timeHorizon, categoryCode, algorithm));

        // Generate sales predictions
        prediction.setSalesPredictions(generateSalesPredictions(timeHorizon, categoryCode));

        // Generate seasonal factors
        prediction.setSeasonalFactors(generateSeasonalFactors(categoryCode));

        // Set prediction confidence
        prediction.setConfidence(generatePredictionConfidence(algorithm, timeHorizon));

        return prediction;
    }

    /**
     * Generate intelligent order suggestions - インテリジェント発注提案
     */
    public OrderSuggestionDto generateOrderSuggestions(String suggestionType, String priority,
                                                      BigDecimal budget) {
        logger.info("Generating order suggestions type: {}, priority: {}, budget: {}",
                   suggestionType, priority, budget);

        LocalDate suggestionDate = LocalDate.now();
        OrderSuggestionDto suggestions = new OrderSuggestionDto(suggestionDate, suggestionType,
                                                              0, BigDecimal.ZERO);

        suggestions.setPriority(priority);

        // Generate book-level suggestions
        List<OrderSuggestionDto.BookOrderSuggestion> bookSuggestions =
            generateBookOrderSuggestions(suggestionType, priority);
        suggestions.setBookSuggestions(bookSuggestions);

        // Generate category-level suggestions
        suggestions.setCategorySuggestions(generateCategoryOrderSuggestions(suggestionType));

        // Calculate totals
        int totalSuggestions = bookSuggestions.size();
        BigDecimal totalOrderValue = bookSuggestions.stream()
            .map(OrderSuggestionDto.BookOrderSuggestion::getTotalCost)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        suggestions.setTotalSuggestions(totalSuggestions);
        suggestions.setTotalOrderValue(totalOrderValue);

        // Generate optimization recommendations
        suggestions.setOptimization(generateOrderOptimization(budget, totalOrderValue));

        // Generate risk factors
        suggestions.setRiskFactors(generateOrderRiskFactors(suggestionType));

        return suggestions;
    }

    private BigDecimal calculatePredictionAccuracy(String algorithm) {
        // Mock implementation - replace with actual accuracy calculation
        switch (algorithm) {
            case "MOVING_AVERAGE": return new BigDecimal("75.5");
            case "SEASONAL": return new BigDecimal("82.3");
            case "TREND_ANALYSIS": return new BigDecimal("78.9");
            default: return new BigDecimal("70.0");
        }
    }

    private List<PredictionDto.DemandPrediction> generateDemandPredictions(String timeHorizon,
                                                                          String categoryCode,
                                                                          String algorithm) {
        List<PredictionDto.DemandPrediction> predictions = new ArrayList<>();

        LocalDate forecastDate = LocalDate.now().plusMonths(1);
        predictions.add(new PredictionDto.DemandPrediction(1L, "Java: The Complete Reference",
                                                          forecastDate, 35, 25));

        return predictions;
    }

    private List<PredictionDto.SalesPrediction> generateSalesPredictions(String timeHorizon, String categoryCode) {
        List<PredictionDto.SalesPrediction> predictions = new ArrayList<>();

        LocalDate startDate = LocalDate.now().plusMonths(1);
        LocalDate endDate = startDate.plusMonths(1);

        predictions.add(new PredictionDto.SalesPrediction("JAVA", getCategoryName("JAVA"),
                                                         startDate, endDate,
                                                         new BigDecimal("16000.00"), 48));

        return predictions;
    }

    private List<PredictionDto.SeasonalFactor> generateSeasonalFactors(String categoryCode) {
        List<PredictionDto.SeasonalFactor> factors = new ArrayList<>();

        factors.add(new PredictionDto.SeasonalFactor("NEW_YEAR", "JAVA", new BigDecimal("1.25")));
        factors.add(new PredictionDto.SeasonalFactor("EXAM_PERIOD", "JAVA", new BigDecimal("1.15")));

        return factors;
    }

    private PredictionDto.PredictionConfidence generatePredictionConfidence(String algorithm, String timeHorizon) {
        return new PredictionDto.PredictionConfidence(new BigDecimal("78.5"), "MEDIUM", "GOOD");
    }

    private List<OrderSuggestionDto.BookOrderSuggestion> generateBookOrderSuggestions(String suggestionType,
                                                                                     String priority) {
        List<OrderSuggestionDto.BookOrderSuggestion> suggestions = new ArrayList<>();

        suggestions.add(new OrderSuggestionDto.BookOrderSuggestion(1L, "Java: The Complete Reference",
                                                                   10, 25, new BigDecimal("45.00"), "LOW_STOCK"));
        suggestions.get(0).setTotalCost(suggestions.get(0).getUnitCost().multiply(new BigDecimal(25)));
        suggestions.get(0).setUrgency("WITHIN_WEEK");
        suggestions.get(0).setDaysUntilStockout(7);

        return suggestions;
    }

    private List<OrderSuggestionDto.CategoryOrderSuggestion> generateCategoryOrderSuggestions(String suggestionType) {
        List<OrderSuggestionDto.CategoryOrderSuggestion> suggestions = new ArrayList<>();

        suggestions.add(new OrderSuggestionDto.CategoryOrderSuggestion("JAVA", getCategoryName("JAVA"),
                                                                      3, new BigDecimal("1350.00"), "RISING"));

        return suggestions;
    }

    private OrderSuggestionDto.OrderOptimization generateOrderOptimization(BigDecimal budget,
                                                                          BigDecimal totalOrderValue) {
        return new OrderSuggestionDto.OrderOptimization(budget, totalOrderValue,
                                                       totalOrderValue.multiply(new BigDecimal("2.2")),
                                                       totalOrderValue.multiply(new BigDecimal("0.4")));
    }

    private List<OrderSuggestionDto.RiskFactor> generateOrderRiskFactors(String suggestionType) {
        List<OrderSuggestionDto.RiskFactor> riskFactors = new ArrayList<>();

        riskFactors.add(new OrderSuggestionDto.RiskFactor("TECH_OBSOLESCENCE", "MEDIUM",
                                                         "Risk of technology becoming outdated",
                                                         "Monitor technology trends and adjust inventory accordingly"));

        return riskFactors;
    }
}
