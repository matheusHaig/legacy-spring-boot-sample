package com.techbookstore.app.dto;

import java.math.BigDecimal;
import java.util.*;

public class OptimizationConstraints {
    private BigDecimal maxBudget;
    private Integer maxItems;
    private Integer maxWeight; // kg
    private BigDecimal minProfitMargin;
    private String priorityFocus; // "PROFIT", "CASH_FLOW", "RISK_MINIMIZATION"

    public OptimizationConstraints() {
        this.maxBudget = BigDecimal.valueOf(50000);
        this.maxItems = 100;
        this.maxWeight = 1000;
        this.minProfitMargin = BigDecimal.valueOf(0.15);
        this.priorityFocus = "PROFIT";
    }

    // Getters and setters
    public BigDecimal getMaxBudget() { return maxBudget; }
    public void setMaxBudget(BigDecimal maxBudget) { this.maxBudget = maxBudget; }

    public Integer getMaxItems() { return maxItems; }
    public void setMaxItems(Integer maxItems) { this.maxItems = maxItems; }

    public Integer getMaxWeight() { return maxWeight; }
    public void setMaxWeight(Integer maxWeight) { this.maxWeight = maxWeight; }

    public BigDecimal getMinProfitMargin() { return minProfitMargin; }
    public void setMinProfitMargin(BigDecimal minProfitMargin) { this.minProfitMargin = minProfitMargin; }

    public String getPriorityFocus() { return priorityFocus; }
    public void setPriorityFocus(String priorityFocus) { this.priorityFocus = priorityFocus; }
}
