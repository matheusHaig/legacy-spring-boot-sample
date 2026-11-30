package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.*;

public final class OptimizationPayloads {
    private OptimizationPayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConstraintAnalysis {
        public int totalBooksNeedingReorder;
        public double totalEstimatedCost;
        public double totalEstimatedRevenue;
        public double estimatedProfit;
        public Map<String, Long> statusBreakdown;
        public List<String> recommendations;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConstraintSensitivity {
        public OptimizationPayloads.AnalyzeConstraintSensitivityBudgetSensitivity budgetSensitivity;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AnalyzeConstraintSensitivityBudgetSensitivity {
        @JsonProperty("20PercentIncrease")
        public OptimizationPayloads.AnalyzeConstraintSensitivityTwentyPercentIncrease value20PercentIncrease;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AnalyzeConstraintSensitivityTwentyPercentIncrease {
        public BigDecimal additionalProfit;
        public Integer additionalItems;
    }
}
