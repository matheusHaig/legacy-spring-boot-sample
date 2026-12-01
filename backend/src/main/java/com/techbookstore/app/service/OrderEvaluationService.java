package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrderEvaluationService {

    /**
     * Analyze risk factors for the order
     */
    List<OrderSuggestionDto.RiskFactor> analyzeRiskFactors(List<OptimalStockDto> stockAnalysis) {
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
    OrderSuggestionDto.OrderOptimization calculateOptimization(List<OptimalStockDto> stockAnalysis) {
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
}
