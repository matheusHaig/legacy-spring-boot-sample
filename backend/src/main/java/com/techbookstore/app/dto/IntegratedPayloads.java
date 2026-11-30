package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.*;

public final class IntegratedPayloads {
    private IntegratedPayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BatchOptimizationResponse {
        public String jobId;
        public String status;
        public Long executionTime;
        public BigDecimal potentialSavings;
        public BigDecimal efficiencyImprovement;
        public IntegratedAnalysisResult.PerformanceMetrics performanceMetrics;
        public java.time.LocalDateTime processedAt;
        public List<IntegratedAnalysisResult.StockOptimizationRecommendation> recommendations;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HealthStatus {
        public String status;
        public java.time.LocalDateTime timestamp;
        public Map<String, String> services;
        public Map<String, String> metrics;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SystemMetrics {
        public String response_time_avg;
        public String cache_hit_rate;
        public Integer concurrent_users;
        public String analysis_success_rate;
        public String memory_usage;
        public String cpu_usage;
        public String thread_pool_utilization;
        public Integer daily_analyses;
        public Integer optimization_recommendations;
        public String forecast_accuracy;
        public java.time.LocalDateTime timestamp;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RealtimeDashboard {
        public InventoryReportDto inventorySummary;
        public IntegratedPayloads.DashboardKpis kpis;
        public List<IntegratedPayloads.QuickTrend> trends;
        public IntegratedPayloads.SystemHealth systemHealth;
        public String error;
        public String status;
        public java.time.LocalDateTime generated_at;
        public Boolean cache_enabled;
        public Integer refresh_interval;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DashboardKpis {
        public Integer totalItems;
        public BigDecimal totalValue;
        public Integer lowStockItems;
        public Integer outOfStockItems;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SystemHealth {
        public String status;
        public LocalDateTime lastUpdated;
        public Long responseTime;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AnalysisMetrics {
        public LocalDate analysisDate;
        public Integer totalBooksAnalyzed;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OptimizationMetrics {
        public Integer recommendationsGenerated;
        public Double optimizationScore;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class QuickTrend {
        public String metric;
        public Double value;
        public String change;
        public String trend;
    }
}
