package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import com.fasterxml.jackson.annotation.*;

public final class ReportPayloads {
    private ReportPayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExecuteCustomAnalysisResults {
        public String analysisType;
        public LocalDate analysisDate;
        public String status;
        public String message;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EnhancedSalesAnalysis {
        public SalesReportDto salesReport;
        public ReportPayloads.TechCategoryBreakdownResult techCategoryBreakdown;
        public ReportPayloads.TechLevelAnalysisResult techLevelAnalysis;
        public ReportPayloads.SeasonalAnalysisResult seasonalAnalysis;
        public ReportPayloads.PriceStrategyAnalysisResult priceStrategyAnalysis;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IntelligentInventoryOptimizationOptimization {
        public InventoryReportDto inventoryReport;
        public List<ReportPayloads.IntelligentReorderSuggestionsSuggestion> intelligentReorderSuggestions;
        public ReportPayloads.DeadStockWarningResult deadStockWarning;
        public ReportPayloads.TechObsolescenceRiskResult techObsolescenceRisk;
        public ReportPayloads.TurnoverOptimizationResult turnoverOptimization;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerTechJourneyJourney {
        public CustomerAnalyticsDto customerAnalytics;
        public ReportPayloads.TechSkillProgressionResult techSkillProgression;
        public ReportPayloads.LearningPathAnalysisResult learningPathAnalysis;
        public ReportPayloads.CustomerLifecycleAnalysisResult customerLifecycleAnalysis;
        public ReportPayloads.ExtendedRfmAnalysisResult extendedRfmAnalysis;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ComprehensiveTechTrendAnalysis {
        public List<TechTrendAlertDto> trendAlerts;
        public ReportPayloads.TechLifecycleAnalysisResult techLifecycleAnalysis;
        public ReportPayloads.EmergingTechDetectionResult emergingTechDetection;
        public ReportPayloads.TechCorrelationAnalysisResult techCorrelationAnalysis;
        public ReportPayloads.TrendPredictionsResult trendPredictions;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryBreakdownResult {
        public List<String> categories;
        public List<Integer> revenues;
        public List<Double> growthRates;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechLevelAnalysisCustomerSegments {
        public Integer students;
        public Integer professionals;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechLevelAnalysisResult {
        public String level;
        public Integer salesVolume;
        public ReportPayloads.TechLevelAnalysisCustomerSegments customerSegments;
        public List<String> popularTopics;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SeasonalAnalysisSeasonalPatterns {
        public Integer spring;
        public Integer summer;
        public Integer fall;
        public Integer winter;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SeasonalAnalysisResult {
        public ReportPayloads.SeasonalAnalysisSeasonalPatterns seasonalPatterns;
        public String academicCalendarImpact;
        public String techEventImpact;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PriceStrategyAnalysisPriceRangePerformance {
        public Integer under3000;
        @JsonProperty("3000-5000")
        public Integer value3000_5000;
        public Integer over5000;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PriceStrategyAnalysisDiscountEffectiveness {
        @JsonProperty("10percent")
        public Double value10percent;
        @JsonProperty("20percent")
        public Double value20percent;
        @JsonProperty("30percent")
        public Double value30percent;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PriceStrategyAnalysisResult {
        public ReportPayloads.PriceStrategyAnalysisPriceRangePerformance priceRangePerformance;
        public ReportPayloads.PriceStrategyAnalysisDiscountEffectiveness discountEffectiveness;
        public String recommendations;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IntelligentReorderSuggestionsSuggestion {
        public Integer bookId;
        public String title;
        public Integer suggestedQuantity;
        public String priority;
        public String reason;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeadStockWarningBook {
        public Integer bookId;
        public String title;
        public Integer daysWithoutSales;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeadStockWarningResult {
        @JsonProperty("60dayThreshold")
        public List<ReportPayloads.DeadStockWarningBook> value60dayThreshold;
        @JsonProperty("90dayThreshold")
        public List<ReportPayloads.DeadStockWarningBook> value90dayThreshold;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechObsolescenceRiskResult {
        public List<String> highRisk;
        public List<String> mediumRisk;
        public List<String> lowRisk;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TurnoverOptimizationResult {
        public Double currentTurnover;
        public Double targetTurnover;
        public List<String> optimizationActions;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechSkillProgressionResult {
        public List<String> skillPath;
        public String currentLevel;
        public List<String> nextRecommendations;
        public String progressRate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LearningPathAnalysisSuccessRates {
        public Double frontend;
        public Double backend;
        public Double fullstack;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LearningPathAnalysisResult {
        public List<String> commonPaths;
        public ReportPayloads.LearningPathAnalysisSuccessRates successRates;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisNewcomer {
        public Integer count;
        public Integer avgValue;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisDeveloping {
        public Integer count;
        public Integer avgValue;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisAdvanced {
        public Integer count;
        public Integer avgValue;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisExpert {
        public Integer count;
        public Integer avgValue;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisStages {
        public ReportPayloads.CustomerLifecycleAnalysisNewcomer newcomer;
        public ReportPayloads.CustomerLifecycleAnalysisDeveloping developing;
        public ReportPayloads.CustomerLifecycleAnalysisAdvanced advanced;
        public ReportPayloads.CustomerLifecycleAnalysisExpert expert;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerLifecycleAnalysisResult {
        public ReportPayloads.CustomerLifecycleAnalysisStages stages;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtendedRfmAnalysisTechChampions {
        public Integer recency;
        public Integer frequency;
        public Integer monetary;
        public Integer techDiversity;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtendedRfmAnalysisTechLoyal {
        public Integer recency;
        public Integer frequency;
        public Integer monetary;
        public Integer techDiversity;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtendedRfmAnalysisEmergingTechAdopters {
        public Integer recency;
        public Integer frequency;
        public Integer monetary;
        public Integer techDiversity;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtendedRfmAnalysisTechRfmSegments {
        public ReportPayloads.ExtendedRfmAnalysisTechChampions techChampions;
        public ReportPayloads.ExtendedRfmAnalysisTechLoyal techLoyal;
        public ReportPayloads.ExtendedRfmAnalysisEmergingTechAdopters emergingTechAdopters;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExtendedRfmAnalysisResult {
        public ReportPayloads.ExtendedRfmAnalysisTechRfmSegments techRfmSegments;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechLifecycleAnalysisResult {
        public List<String> emerging;
        public List<String> growth;
        public List<String> mature;
        public List<String> declining;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmergingTechDetectionTech {
        public String tech;
        public Double growthRate;
        public Double confidence;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmergingTechDetectionResult {
        public List<ReportPayloads.EmergingTechDetectionTech> newTechnologies;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCorrelationAnalysisStrongCorrelations {
        public List<String> React;
        public List<String> Kubernetes;
        public List<String> Python;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCorrelationAnalysisResult {
        public ReportPayloads.TechCorrelationAnalysisStrongCorrelations strongCorrelations;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TrendPredictionsPrediction {
        public String tech;
        public Double predictedGrowth;
        public Double confidence;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TrendPredictionsResult {
        public List<ReportPayloads.TrendPredictionsPrediction> predictions;
        public String horizon;
    }
}
