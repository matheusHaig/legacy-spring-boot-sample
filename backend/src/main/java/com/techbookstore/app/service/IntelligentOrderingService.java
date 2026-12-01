package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class IntelligentOrderingService {

    private static final Logger logger = LoggerFactory.getLogger(IntelligentOrderingService.class);

    private final OptimalStockCalculatorService optimalStockCalculatorService;
    private final OrderStrategyService orderStrategyService;
    private final OrderEvaluationService orderEvaluationService;

    public IntelligentOrderingService(
            OptimalStockCalculatorService optimalStockCalculatorService,
            OrderStrategyService orderStrategyService,
            OrderEvaluationService orderEvaluationService) {
        this.optimalStockCalculatorService = optimalStockCalculatorService;
        this.orderStrategyService = orderStrategyService;
        this.orderEvaluationService = orderEvaluationService;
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
                suggestion = orderStrategyService.generateEmergencyOrderSuggestion(stockAnalysis);
                break;
            case "STRATEGIC":
                suggestion = orderStrategyService.generateStrategicOrderSuggestion(stockAnalysis);
                break;
            case "SEASONAL":
                suggestion = orderStrategyService.generateSeasonalOrderSuggestion(stockAnalysis);
                break;
            case "OPTIMIZED":
                suggestion = orderStrategyService.generateOptimizedOrderSuggestion(stockAnalysis);
                break;
            default:
                suggestion = orderStrategyService.generateOptimizedOrderSuggestion(stockAnalysis);
                break;
        }
        
        // Add risk analysis
        suggestion.setRiskFactors(orderEvaluationService.analyzeRiskFactors(stockAnalysis));
        
        // Add optimization recommendations
        suggestion.setOptimization(orderEvaluationService.calculateOptimization(stockAnalysis));
        
        logger.info("Generated order suggestion with {} category suggestions", 
                   suggestion.getCategorySuggestions().size());
        
        return suggestion;
    }
}
