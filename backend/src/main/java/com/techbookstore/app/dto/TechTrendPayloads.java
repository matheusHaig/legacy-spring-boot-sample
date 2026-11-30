package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.*;

public final class TechTrendPayloads {
    private TechTrendPayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechTrendReport {
        public TechTrendPayloads.MarketOverview marketOverview;
        public List<TechCategoryAnalysisDto> categoryAnalysis;
        public List<TechTrendPayloads.EmergingTechnology> emergingTechnologies;
        public TechTrendPayloads.TechnologyCorrelations technologyCorrelations;
        public List<TechTrendPayloads.InvestmentRecommendation> investmentRecommendations;
        public LocalDate reportDate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechnologyCorrelations {
        public List<TechTrendPayloads.TechnologyRelationship> relationships;
        public Integer totalRelationships;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LifecycleDistribution {
        public Map<String, Long> distribution;
        public Integer totalCategories;
        public LocalDate analysisDate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MarketOverview {
        public BigDecimal totalMarketRevenue;
        public BigDecimal averageGrowthRate;
        public Integer totalCategories;
        public LocalDate analysisDate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EmergingTechnology {
        public String categoryCode;
        public String categoryName;
        public BigDecimal emergingScore;
        public BigDecimal growthRate;
        public String lifecycleStage;
        public LocalDate analysisDate;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TechnologyRelationship {
        public String primaryTech;
        public String relatedTech;
        public String relationshipType;
        public BigDecimal correlationStrength;
        public String confidenceLevel;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InvestmentRecommendation {
        public String categoryCode;
        public String categoryName;
        public String lifecycleStage;
        public BigDecimal growthRate;
        public BigDecimal investmentScore;
        public String recommendation;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HealthStatus {
        public String status;
        public String service;
        public Long timestamp;
    }
}
