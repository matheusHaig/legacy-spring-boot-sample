package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InventoryReportService {

    private static final Logger logger = LoggerFactory.getLogger(InventoryReportService.class);

    private final BookRepository bookRepository;

    public InventoryReportService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Generate inventory report.
     */
    public InventoryReportDto generateInventoryReport() {
        return generateInventoryReport(null, null, null, null, null, null);
    }

    /**
     * Generate enhanced inventory report with filtering capabilities.
     * Phase 1 enhancement with comprehensive filtering and analytics.
     */
    public InventoryReportDto generateInventoryReport(String category, String level, String publisher,
                                                     String stockStatus, String priceRange, Integer publicationYear) {
        logger.info("Generating enhanced inventory report with filters - category: {}, level: {}, publisher: {}, stockStatus: {}, priceRange: {}, publicationYear: {}",
                   category, level, publisher, stockStatus, priceRange, publicationYear);

        LocalDate reportDate = LocalDate.now();

        // Calculate filtered metrics
        InventoryMetrics metrics = calculateInventoryMetrics(category, level, publisher, stockStatus, priceRange, publicationYear);

        InventoryReportDto report = new InventoryReportDto(reportDate, metrics.getTotalProducts(),
                                                          metrics.getLowStockCount(), metrics.getOutOfStockCount(),
                                                          metrics.getTotalInventoryValue());

        // Add filtered inventory items
        report.setItems(generateFilteredInventoryItems(category, level, publisher, stockStatus, priceRange, publicationYear));

        // Add reorder suggestions based on filters
        report.setReorderSuggestions(generateFilteredReorderSuggestions(category, level, publisher));

        // Add enhanced turnover summary with analytics
        report.setTurnoverSummary(generateEnhancedTurnoverSummary(category));

        // Add new analytics fields
        report.setDeadStockItems(metrics.getDeadStockCount());
        report.setDeadStockValue(metrics.getDeadStockValue());
        report.setAverageTurnoverRate(metrics.getAverageTurnoverRate());
        report.setObsolescenceRiskIndex(metrics.getObsolescenceRiskIndex());

        return report;
    }

    /**
     * Calculate inventory metrics with filtering.
     */
    private InventoryMetrics calculateInventoryMetrics(String category, String level, String publisher,
                                                      String stockStatus, String priceRange, Integer publicationYear) {
        // This would normally query the database with filters
        // For Phase 1, using enhanced mock data with realistic calculations

        Integer totalProducts = Math.toIntExact(bookRepository.count());

        // Apply filtering logic (simplified for Phase 1)
        if (category != null) totalProducts = (int)(totalProducts * 0.7);
        if (level != null) totalProducts = (int)(totalProducts * 0.6);
        if (publisher != null) totalProducts = (int)(totalProducts * 0.5);

        // Calculate enhanced metrics
        Integer lowStockCount = Math.max(1, totalProducts / 10);
        Integer outOfStockCount = Math.max(0, totalProducts / 20);
        Integer deadStockCount = Math.max(0, totalProducts / 15);

        BigDecimal totalInventoryValue = new BigDecimal(totalProducts * 3500);
        BigDecimal deadStockValue = totalInventoryValue.multiply(new BigDecimal("0.08"));
        Double averageTurnoverRate = 4.2 + (Math.random() * 2 - 1); // 3.2 - 5.2 range
        Double obsolescenceRiskIndex = Math.random() * 100; // 0-100 scale

        return new InventoryMetrics(totalProducts, lowStockCount, outOfStockCount, deadStockCount,
                                   totalInventoryValue, deadStockValue, averageTurnoverRate, obsolescenceRiskIndex);
    }

    /**
     * Generate enhanced turnover summary with category analysis.
     */
    private InventoryReportDto.InventoryTurnoverSummary generateEnhancedTurnoverSummary(String category) {
        Double averageTurnover = 4.2;
        String highestCategory = "Java";
        String lowestCategory = "Database";

        if (category != null) {
            // Adjust based on category filter
            switch (category.toLowerCase()) {
                case "java":
                    averageTurnover = 5.1;
                    highestCategory = "Spring";
                    lowestCategory = "Legacy Java";
                    break;
                case "python":
                    averageTurnover = 4.8;
                    highestCategory = "AI/ML";
                    lowestCategory = "Python 2.x";
                    break;
                case "javascript":
                    averageTurnover = 4.5;
                    highestCategory = "React";
                    lowestCategory = "jQuery";
                    break;
                default:
                    averageTurnover = 3.8;
            }
        }

        return new InventoryReportDto.InventoryTurnoverSummary(averageTurnover, highestCategory, lowestCategory);
    }

    /**
     * Generate filtered inventory items.
     */
    private List<InventoryAnalysisDto.StockLevelItem> generateFilteredInventoryItems(String category, String level,
                                                                                 String publisher, String stockStatus,
                                                                                 String priceRange, Integer publicationYear) {
        // Enhanced mock data with filtering simulation
        List<InventoryAnalysisDto.StockLevelItem> items = generateInventoryItems();

        // Apply basic filtering (simplified for Phase 1)
        if (category != null) {
            items = items.stream()
                   .filter(item -> item.getCategory().toLowerCase().contains(category.toLowerCase()))
                   .collect(java.util.stream.Collectors.toList());
        }

        if (stockStatus != null) {
            items = items.stream()
                   .filter(item -> item.getStockStatus().equals(stockStatus))
                   .collect(java.util.stream.Collectors.toList());
        }

        return items;
    }

    /**
     * Generate filtered reorder suggestions.
     */
    private List<InventoryReportDto.ReorderSuggestion> generateFilteredReorderSuggestions(String category, String level, String publisher) {
        List<InventoryReportDto.ReorderSuggestion> suggestions = generateReorderSuggestions();

        // Apply category filter if specified
        // Note: ReorderSuggestion doesn't have category field, so we filter by title patterns for now
        if (category != null) {
            suggestions = suggestions.stream()
                         .filter(s -> s.getTitle().toLowerCase().contains(category.toLowerCase()))
                         .collect(java.util.stream.Collectors.toList());
        }

        return suggestions;
    }

    private List<InventoryAnalysisDto.StockLevelItem> generateInventoryItems() {
        return Arrays.asList(
            new InventoryAnalysisDto.StockLevelItem(1L, "Javaプログラミング入門", "Java", 15, 10, "OK", new BigDecimal("2880.00"), new BigDecimal("43200.00")),
            new InventoryAnalysisDto.StockLevelItem(2L, "Spring Boot実践ガイド", "Spring", 8, 10, "LOW", new BigDecimal("4050.00"), new BigDecimal("32400.00")),
            new InventoryAnalysisDto.StockLevelItem(3L, "React開発現場のテクニック", "React", 12, 8, "OK", new BigDecimal("3420.00"), new BigDecimal("41040.00")),
            new InventoryAnalysisDto.StockLevelItem(4L, "Python機械学習プログラミング", "Python", 0, 5, "OUT", new BigDecimal("3780.00"), new BigDecimal("0.00")),
            new InventoryAnalysisDto.StockLevelItem(5L, "AWSクラウド設計・構築ガイド", "AWS", 6, 8, "LOW", new BigDecimal("3240.00"), new BigDecimal("19440.00"))
        );
    }

    private List<InventoryReportDto.ReorderSuggestion> generateReorderSuggestions() {
        return Arrays.asList(
            new InventoryReportDto.ReorderSuggestion(4L, "Python機械学習プログラミング", 0, 10, "HIGH", 0),
            new InventoryReportDto.ReorderSuggestion(2L, "Spring Boot実践ガイド", 8, 5, "MEDIUM", 12),
            new InventoryReportDto.ReorderSuggestion(5L, "AWSクラウド設計・構築ガイド", 6, 5, "MEDIUM", 18)
        );
    }

    /**
     * Generate inventory turnover report with optional category filter.
     */
    public InventoryReportDto generateInventoryTurnoverReport(String category) {
        logger.info("Generating inventory turnover report for category: {}", category);

        InventoryReportDto report = new InventoryReportDto();
        report.setTurnoverSummary(new InventoryReportDto.InventoryTurnoverSummary(
            4.2, category != null ? category : "All", "Top performing category"));

        return report;
    }

    /**
     * Generate reorder suggestions report.
     */
    public InventoryReportDto generateReorderSuggestionsReport() {
        logger.info("Generating reorder suggestions report");

        InventoryReportDto report = new InventoryReportDto();
        report.setReorderSuggestions(generateReorderSuggestions());

        return report;
    }

    private static class InventoryMetrics {
        private final Integer totalProducts;
        private final Integer lowStockCount;
        private final Integer outOfStockCount;
        private final Integer deadStockCount;
        private final BigDecimal totalInventoryValue;
        private final BigDecimal deadStockValue;
        private final Double averageTurnoverRate;
        private final Double obsolescenceRiskIndex;

        public InventoryMetrics(Integer totalProducts, Integer lowStockCount, Integer outOfStockCount,
                               Integer deadStockCount, BigDecimal totalInventoryValue, BigDecimal deadStockValue,
                               Double averageTurnoverRate, Double obsolescenceRiskIndex) {
            this.totalProducts = totalProducts;
            this.lowStockCount = lowStockCount;
            this.outOfStockCount = outOfStockCount;
            this.deadStockCount = deadStockCount;
            this.totalInventoryValue = totalInventoryValue;
            this.deadStockValue = deadStockValue;
            this.averageTurnoverRate = averageTurnoverRate;
            this.obsolescenceRiskIndex = obsolescenceRiskIndex;
        }

        // Getters
        public Integer getTotalProducts() { return totalProducts; }
        public Integer getLowStockCount() { return lowStockCount; }
        public Integer getOutOfStockCount() { return outOfStockCount; }
        public Integer getDeadStockCount() { return deadStockCount; }
        public BigDecimal getTotalInventoryValue() { return totalInventoryValue; }
        public BigDecimal getDeadStockValue() { return deadStockValue; }
        public Double getAverageTurnoverRate() { return averageTurnoverRate; }
        public Double getObsolescenceRiskIndex() { return obsolescenceRiskIndex; }
    }
}
