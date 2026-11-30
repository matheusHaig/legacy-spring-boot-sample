package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class DemandPlanningReportController {

    private static final Logger logger = LoggerFactory.getLogger(DemandPlanningReportController.class);

    private final DemandPlanningAnalysisService demandPlanningAnalysisService;

    public DemandPlanningReportController(DemandPlanningAnalysisService demandPlanningAnalysisService) {
        this.demandPlanningAnalysisService = demandPlanningAnalysisService;
    }

    /**
     * Get demand predictions using advanced algorithms.
     *
     * @param timeHorizon prediction time horizon (SHORT_TERM, MEDIUM_TERM, LONG_TERM)
     * @param categoryCode optional category filter
     * @param algorithm prediction algorithm (MOVING_AVERAGE, SEASONAL, TREND_ANALYSIS)
     * @return demand predictions
     */
    @GetMapping("/predictions/demand")
    public ResponseEntity<PredictionDto> getDemandPredictions(
            @RequestParam(defaultValue = "MEDIUM_TERM") String timeHorizon,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(defaultValue = "SEASONAL") String algorithm) {

        logger.info("Getting demand predictions with horizon: {}, category: {}, algorithm: {}",
                   timeHorizon, categoryCode, algorithm);

        PredictionDto predictions = demandPlanningAnalysisService.predictDemand(timeHorizon, categoryCode, algorithm);
        return ResponseEntity.ok(predictions);
    }

    /**
     * Get intelligent order suggestions.
     *
     * @param suggestionType type of suggestions (REORDER, NEW_STOCK, SEASONAL_PREP, TREND_BASED)
     * @param priority priority level (HIGH, MEDIUM, LOW)
     * @param budget optional budget constraint
     * @return order suggestions
     */
    @GetMapping("/suggestions/orders")
    public ResponseEntity<OrderSuggestionDto> getOrderSuggestions(
            @RequestParam(defaultValue = "REORDER") String suggestionType,
            @RequestParam(defaultValue = "MEDIUM") String priority,
            @RequestParam(required = false) BigDecimal budget) {

        logger.info("Getting order suggestions type: {}, priority: {}, budget: {}",
                   suggestionType, priority, budget);

        OrderSuggestionDto suggestions = demandPlanningAnalysisService.generateOrderSuggestions(suggestionType, priority, budget);
        return ResponseEntity.ok(suggestions);
    }

    /**
     * Get seasonal trend analysis.
     *
     * @param seasonType type of seasonal analysis (QUARTERLY, MONTHLY, ACADEMIC_YEAR)
     * @param categoryCode optional category filter
     * @return seasonal trend analysis
     */
    @GetMapping("/trends/seasonal")
    public ResponseEntity<SeasonalTrendDto> getSeasonalTrends(
            @RequestParam(defaultValue = "QUARTERLY") String seasonType,
            @RequestParam(required = false) String categoryCode) {

        logger.info("Getting seasonal trends type: {}, category: {}", seasonType, categoryCode);

        // Mock implementation for now - in real implementation, call analyticsService
        SeasonalTrendDto seasonalTrend = new SeasonalTrendDto(LocalDate.now(), seasonType, "Q1");
        return ResponseEntity.ok(seasonalTrend);
    }

    /**
     * Get competitor analysis.
     *
     * @param analysisScope scope of analysis (CATEGORY, MARKET, PRICE, TECHNOLOGY)
     * @param categoryCode optional category filter
     * @return competitor analysis
     */
    @GetMapping("/analysis/competitors")
    public ResponseEntity<CompetitorAnalysisDto> getCompetitorAnalysis(
            @RequestParam(defaultValue = "CATEGORY") String analysisScope,
            @RequestParam(required = false) String categoryCode) {

        logger.info("Getting competitor analysis scope: {}, category: {}", analysisScope, categoryCode);

        // Mock implementation for now - in real implementation, call analyticsService
        CompetitorAnalysisDto competitorAnalysis = new CompetitorAnalysisDto(LocalDate.now(), analysisScope);
        return ResponseEntity.ok(competitorAnalysis);
    }
}
