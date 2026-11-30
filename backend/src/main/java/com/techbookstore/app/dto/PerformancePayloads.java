package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import com.fasterxml.jackson.annotation.*;

public final class PerformancePayloads {
    private PerformancePayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CalculateMetricsMetrics {
        public Double systemLoad;
        public Double memoryUsage;
        public Double cacheHitRate;
        public Long averageResponseTime;
        public Double inventoryTurnoverRate;
        public Double stockAccuracy;
        public Double forecastAccuracy;
        public Double overallPerformanceScore;
        public Integer optimizationOpportunities;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OptimizationRecommendationsRecommendations {
        public String cacheOptimization;
        public String queryOptimization;
        public String batchProcessing;
    }
}
