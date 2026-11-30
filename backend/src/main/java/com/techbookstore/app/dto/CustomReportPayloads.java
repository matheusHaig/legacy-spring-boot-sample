package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.*;

public final class CustomReportPayloads {
    private CustomReportPayloads() {}

    public interface ReportData {}

    public interface DrillDownData {}

    public record EmptyDrillDownData() implements DrillDownData {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BasicSalesReportData implements CustomReportPayloads.ReportData {
        public SalesReportDto salesReport;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SalesByTechCategoryData implements CustomReportPayloads.ReportData {
        public SalesReportDto salesReport;
        public List<CustomReportPayloads.TechCategoryBreakdownCategory> techCategoryBreakdown;
        public CustomReportPayloads.TechCategoryGrowthRatesResult growthRates;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerTechJourneyData implements CustomReportPayloads.ReportData {
        public CustomerAnalyticsDto customerAnalytics;
        public List<CustomReportPayloads.LearningPathsPath> learningPaths;
        public CustomReportPayloads.SkillProgressionResult skillProgression;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InventoryOptimizationData implements CustomReportPayloads.ReportData {
        public InventoryReportDto inventoryReport;
        public List<InventoryReportDto.ReorderSuggestion> reorderSuggestions;
        public List<CustomReportPayloads.ObsolescenceRiskBook> obsolescenceRisk;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechTrendForecastData implements CustomReportPayloads.ReportData {
        public List<TechTrendAlertDto> trendAlerts;
        public CustomReportPayloads.TrendForecastResult forecastData;
        public List<CustomReportPayloads.EmergingTechAnalysisTech> emergingTech;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryBreakdownCategory {
        public String category;
        public BigDecimal revenue;
        public Double growth;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryGrowthRatesQuarterlyGrowth {
        @JsonProperty("AI/ML")
        public Double AI_ML;
        public Double Cloud;
        public Double WebDev;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryGrowthRatesYearOverYear {
        @JsonProperty("AI/ML")
        public Double AI_ML;
        public Double Cloud;
        public Double WebDev;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryGrowthRatesResult {
        public CustomReportPayloads.TechCategoryGrowthRatesQuarterlyGrowth quarterlyGrowth;
        public CustomReportPayloads.TechCategoryGrowthRatesYearOverYear yearOverYear;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LearningPathsPath {
        public String path;
        public Integer frequency;
        public Double successRate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SkillProgressionAverageProgressionTime {
        public Integer Java;
        public Integer Python;
        public Integer React;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SkillProgressionRetentionRates {
        public Double Beginner;
        public Double Intermediate;
        public Double Advanced;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SkillProgressionResult {
        public CustomReportPayloads.SkillProgressionAverageProgressionTime averageProgressionTime;
        public CustomReportPayloads.SkillProgressionRetentionRates retentionRates;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ObsolescenceRiskBook {
        public String book;
        public String riskLevel;
        public Integer daysWithoutSales;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TrendForecastResult {
        public List<String> risingTrends;
        public List<String> decliningTrends;
        public List<String> emergingTrends;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmergingTechAnalysisTech {
        public String tech;
        public String stage;
        public Double predictedGrowth;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechCategoryDrillDownResult implements CustomReportPayloads.DrillDownData {
        public String drillDownType;
        public List<CustomReportPayloads.TechCategoryBreakdownCategory> data;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerSegmentDrillDownResult implements CustomReportPayloads.DrillDownData {
        public String drillDownType;
        public List<CustomReportPayloads.LearningPathsPath> data;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TimePeriodDrillDownData {
        public String timeBreakdown;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TimePeriodDrillDownResult implements CustomReportPayloads.DrillDownData {
        public String drillDownType;
        public CustomReportPayloads.TimePeriodDrillDownData data;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BookLevelDrillDownData {
        public String levelBreakdown;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BookLevelDrillDownResult implements CustomReportPayloads.DrillDownData {
        public String drillDownType;
        public CustomReportPayloads.BookLevelDrillDownData data;
    }
}
