package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class SalesReportController {

    private static final Logger logger = LoggerFactory.getLogger(SalesReportController.class);

    private final SalesReportService salesReportService;
    private final SalesAnalyticsService salesAnalyticsService;
    private final EnhancedSalesReportService enhancedSalesReportService;

    public SalesReportController(
            SalesReportService salesReportService,
            SalesAnalyticsService salesAnalyticsService,
            EnhancedSalesReportService enhancedSalesReportService) {
        this.salesReportService = salesReportService;
        this.salesAnalyticsService = salesAnalyticsService;
        this.enhancedSalesReportService = enhancedSalesReportService;
    }

    /**
     * Generate sales report for the specified date range.
     *
     * @param startDate start date for the report
     * @param endDate end date for the report
     * @return sales report data
     */
    @GetMapping("/sales")
    public ResponseEntity<SalesReportDto> getSalesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @NotNull LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @NotNull LocalDate endDate) {

        logger.info("Generating sales report from {} to {}", startDate, endDate);

        validateDateRange(startDate, endDate);

        SalesReportDto report = salesReportService.generateSalesReport(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    /**
     * Get sales trend data for charts.
     *
     * @param startDate start date for the trend analysis
     * @param endDate end date for the trend analysis
     * @return sales trend data
     */
    @GetMapping("/sales/trend")
    public ResponseEntity<SalesReportDto> getSalesTrend(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @NotNull LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @NotNull LocalDate endDate) {

        logger.info("Getting sales trend from {} to {}", startDate, endDate);

        validateDateRange(startDate, endDate);

        SalesReportDto report = salesReportService.generateSalesTrendReport(startDate, endDate);
        return ResponseEntity.ok(report);
    }

    /**
     * Get sales ranking data.
     *
     * @param category optional category filter
     * @param limit maximum number of items to return
     * @return sales ranking data
     */
    @GetMapping("/sales/ranking")
    public ResponseEntity<SalesReportDto> getSalesRanking(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {

        logger.info("Getting sales ranking for category: {}, limit: {}", category, limit);

        SalesReportDto report = salesReportService.generateSalesRankingReport(category, limit);
        return ResponseEntity.ok(report);
    }

    /**
     * Get category-specific trend analysis.
     *
     * @param category category to analyze
     * @param days number of days to analyze (default 90)
     * @return category trend data
     */
    @GetMapping("/tech-trends/categories")
    public ResponseEntity<SalesReportDto> getCategoryTrends(
            @RequestParam @NotNull String category,
            @RequestParam(defaultValue = "90") @Min(1) @Max(365) int days) {
        logger.info("Getting trends for category: {} over {} days", category, days);

        SalesReportDto report = salesReportService.generateCategoryTrendsReport(category, days);
        return ResponseEntity.ok(report);
    }

    /**
     * Generate custom report based on parameters.
     *
     * @param request custom report request
     * @return custom report data
     */
    @PostMapping("/custom")
    public ResponseEntity<SalesReportDto> generateCustomReport(@Valid @RequestBody CustomReportRequest request) {
        logger.info("Generating custom report: {}", request.getReportType());

        if (!request.isValidDateRange()) {
            throw new IllegalArgumentException("Invalid date range: start date must be before end date");
        }

        SalesReportDto report = salesReportService.generateCustomReport(request);
        return ResponseEntity.ok(report);
    }

    /**
     * Validates that the start date is not after the end date.
     *
     * @param startDate the start date
     * @param endDate the end date
     * @throws IllegalArgumentException if start date is after end date
     */
    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }

        LocalDate maxPastDate = LocalDate.now().minusYears(5);
        if (startDate.isBefore(maxPastDate)) {
            throw new IllegalArgumentException("Start date cannot be more than 5 years in the past");
        }

        LocalDate maxFutureDate = LocalDate.now().plusDays(1);
        if (endDate.isAfter(maxFutureDate)) {
            throw new IllegalArgumentException("End date cannot be in the future");
        }
    }

    /**
     * Get detailed sales analysis with multi-dimensional filtering.
     *
     * @param startDate start date for analysis
     * @param endDate end date for analysis
     * @param categoryCode optional technology category filter
     * @param customerSegment optional customer segment filter
     * @return detailed sales analysis
     */
    @GetMapping("/sales/analysis")
    public ResponseEntity<SalesAnalysisDto> getSalesAnalysis(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) String customerSegment) {

        logger.info("Getting sales analysis from {} to {}, category: {}, segment: {}",
                   startDate, endDate, categoryCode, customerSegment);

        validateDateRange(startDate, endDate);

        SalesAnalysisDto analysis = salesAnalyticsService.generateSalesAnalysis(startDate, endDate,
                                                                          categoryCode, customerSegment);
        return ResponseEntity.ok(analysis);
    }

    /**
     * Get profitability analysis with tech book specific metrics.
     *
     * @param startDate start date for analysis
     * @param endDate end date for analysis
     * @param analysisLevel analysis level (BOOK, CATEGORY, SEGMENT)
     * @return profitability analysis
     */
    @GetMapping("/profitability")
    public ResponseEntity<List<SalesAnalysisDto.ProfitabilityItem>> getProfitabilityAnalysis(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "CATEGORY") String analysisLevel) {

        logger.info("Getting profitability analysis from {} to {}, level: {}", startDate, endDate, analysisLevel);

        validateDateRange(startDate, endDate);

        List<SalesAnalysisDto.ProfitabilityItem> profitability =
            salesAnalyticsService.calculateProfitability(startDate, endDate, analysisLevel);
        return ResponseEntity.ok(profitability);
    }

    /**
     * Get enhanced sales analysis with tech category breakdown.
     * Phase 2: Enhanced sales analysis
     *
     * @param startDate start date for analysis
     * @param endDate end date for analysis
     * @param techLevel optional tech level filter (BEGINNER, INTERMEDIATE, ADVANCED)
     * @return enhanced sales analysis
     */
    @GetMapping("/sales/enhanced-analysis")
    public ResponseEntity<ReportPayloads.EnhancedSalesAnalysis> getEnhancedSalesAnalysis(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String techLevel) {
        validateDateRange(startDate, endDate);
        return ResponseEntity.ok(enhancedSalesReportService.generateEnhancedSalesAnalysis(startDate, endDate, techLevel));
    }
}
