package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class InventoryReportController {

    private static final Logger logger = LoggerFactory.getLogger(InventoryReportController.class);

    private final InventoryReportService inventoryReportService;
    private final InventoryAnalyticsService inventoryAnalyticsService;
    private final InventoryOptimizationReportService inventoryOptimizationReportService;

    public InventoryReportController(
            InventoryReportService inventoryReportService,
            InventoryAnalyticsService inventoryAnalyticsService,
            InventoryOptimizationReportService inventoryOptimizationReportService) {
        this.inventoryReportService = inventoryReportService;
        this.inventoryAnalyticsService = inventoryAnalyticsService;
        this.inventoryOptimizationReportService = inventoryOptimizationReportService;
    }

    /**
     * Generate inventory report.
     *
     * @return inventory report data
     */
    @GetMapping("/inventory")
    public ResponseEntity<InventoryReportDto> getInventoryReport() {
        logger.info("Generating basic inventory report");

        InventoryReportDto report = inventoryReportService.generateInventoryReport();
        return ResponseEntity.ok(report);
    }

    /**
     * Generate enhanced inventory report with filtering capabilities.
     * Phase 1 enhancement with comprehensive filtering and analytics.
     *
     * @param category optional technology category filter (Java, Python, React, etc.)
     * @param level optional technical level filter (BEGINNER, INTERMEDIATE, ADVANCED)
     * @param publisher optional publisher filter
     * @param stockStatus optional stock status filter (NORMAL, LOW, CRITICAL, OVERSTOCK)
     * @param priceRange optional price range filter (~3000, 3000-5000, 5000+)
     * @param publicationYear optional publication year filter
     * @return enhanced inventory report with analytics
     */
    @GetMapping("/inventory/enhanced")
    public ResponseEntity<InventoryReportDto> getEnhancedInventoryReport(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String publisher,
            @RequestParam(required = false) String stockStatus,
            @RequestParam(required = false) String priceRange,
            @RequestParam(required = false) Integer publicationYear) {
        logger.info("Generating enhanced inventory report with filters - category: {}, level: {}, publisher: {}, stockStatus: {}, priceRange: {}, publicationYear: {}",
                   category, level, publisher, stockStatus, priceRange, publicationYear);

        InventoryReportDto report = inventoryReportService.generateInventoryReport(category, level, publisher,
                                                                         stockStatus, priceRange, publicationYear);
        return ResponseEntity.ok(report);
    }

    /**
     * Get inventory turnover analysis.
     *
     * @param category optional category filter
     * @return inventory turnover data
     */
    @GetMapping("/inventory/turnover")
    public ResponseEntity<InventoryReportDto> getInventoryTurnover(
            @RequestParam(required = false) String category) {

        logger.info("Getting inventory turnover for category: {}", category);

        InventoryReportDto report = inventoryReportService.generateInventoryTurnoverReport(category);
        return ResponseEntity.ok(report);
    }

    /**
     * Get reorder suggestions.
     *
     * @return reorder suggestions
     */
    @GetMapping("/inventory/reorder")
    public ResponseEntity<InventoryReportDto> getReorderSuggestions() {
        logger.info("Getting reorder suggestions");

        InventoryReportDto report = inventoryReportService.generateReorderSuggestionsReport();
        return ResponseEntity.ok(report);
    }

    /**
     * Get detailed inventory analysis with turnover and obsolescence risk.
     *
     * @param categoryCode optional category filter
     * @param analysisType type of analysis (TURNOVER, DEAD_STOCK, OBSOLESCENCE)
     * @return detailed inventory analysis
     */
    @GetMapping("/inventory/analysis")
    public ResponseEntity<InventoryAnalysisDto> getInventoryAnalysis(
            @RequestParam(required = false) String categoryCode,
            @RequestParam(defaultValue = "COMPREHENSIVE") String analysisType) {

        logger.info("Getting inventory analysis for category: {}, type: {}", categoryCode, analysisType);

        InventoryAnalysisDto analysis = inventoryAnalyticsService.generateInventoryAnalysis(categoryCode, analysisType);
        return ResponseEntity.ok(analysis);
    }

    /**
     * Get intelligent inventory optimization suggestions.
     * Phase 2: Inventory optimization
     *
     * @param categoryCode optional category filter
     * @param riskLevel risk assessment level (LOW, MEDIUM, HIGH)
     * @return inventory optimization suggestions
     */
    @GetMapping("/inventory/intelligent-optimization")
    public ResponseEntity<ReportPayloads.IntelligentInventoryOptimizationOptimization> getIntelligentInventoryOptimization(
            @RequestParam(required = false) String categoryCode,
            @RequestParam(defaultValue = "MEDIUM") String riskLevel) {
        return ResponseEntity.ok(inventoryOptimizationReportService.generateIntelligentInventoryOptimization(categoryCode, riskLevel));
    }
}
