package com.techbookstore.app.dto;

import com.techbookstore.app.dto.OptimalStockDto;
import java.math.BigDecimal;
import java.util.*;

public class OptimizationResult {
    private List<OptimalStockDto> selectedBooks;
    private BigDecimal totalCost;
    private BigDecimal totalRevenue;
    private BigDecimal totalProfit;
    private Integer totalItems;
    private Double optimizationScore;
    private List<String> constraintViolations;
    private OptimizationMetrics metrics;

    public OptimizationResult() {
        this.selectedBooks = new ArrayList<>();
        this.constraintViolations = new ArrayList<>();
        this.metrics = new OptimizationMetrics();
    }

    // Getters and setters
    public List<OptimalStockDto> getSelectedBooks() { return selectedBooks; }
    public void setSelectedBooks(List<OptimalStockDto> selectedBooks) { this.selectedBooks = selectedBooks; }

    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public BigDecimal getTotalProfit() { return totalProfit; }
    public void setTotalProfit(BigDecimal totalProfit) { this.totalProfit = totalProfit; }

    public Integer getTotalItems() { return totalItems; }
    public void setTotalItems(Integer totalItems) { this.totalItems = totalItems; }

    public Double getOptimizationScore() { return optimizationScore; }
    public void setOptimizationScore(Double optimizationScore) { this.optimizationScore = optimizationScore; }

    public List<String> getConstraintViolations() { return constraintViolations; }
    public void setConstraintViolations(List<String> constraintViolations) { this.constraintViolations = constraintViolations; }

    public OptimizationMetrics getMetrics() { return metrics; }
    public void setMetrics(OptimizationMetrics metrics) { this.metrics = metrics; }
}
