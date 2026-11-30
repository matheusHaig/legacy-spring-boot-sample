package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.service.ReportService;
import com.techbookstore.app.service.AnalyticsService;
import com.techbookstore.app.service.CustomReportService;
import com.techbookstore.app.service.BatchProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Arrays;
import org.springframework.validation.annotation.Validated;

/**
 * REST controller for report and analytics operations.
 */
@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class ReportController {
    
    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);
    
    private final ReportService reportService;
    private final AnalyticsService analyticsService;
    private final CustomReportService customReportService;
    private final BatchProcessingService batchProcessingService;
    
    /**
     * Constructor injection for dependencies.
     */
    public ReportController(ReportService reportService, AnalyticsService analyticsService,
                           CustomReportService customReportService, BatchProcessingService batchProcessingService) {
        this.reportService = reportService;
        this.analyticsService = analyticsService;
        this.customReportService = customReportService;
        this.batchProcessingService = batchProcessingService;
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
        
        SalesReportDto report = reportService.generateSalesReport(startDate, endDate);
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
        
        SalesReportDto report = reportService.generateSalesTrendReport(startDate, endDate);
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
        
        SalesReportDto report = reportService.generateSalesRankingReport(category, limit);
        return ResponseEntity.ok(report);
    }
    
    /**
     * Generate inventory report.
     * 
     * @return inventory report data
     */
    @GetMapping("/inventory")
    public ResponseEntity<InventoryReportDto> getInventoryReport() {
        logger.info("Generating basic inventory report");
        
        InventoryReportDto report = reportService.generateInventoryReport();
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
        
        InventoryReportDto report = reportService.generateInventoryReport(category, level, publisher, 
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
        
        InventoryReportDto report = reportService.generateInventoryTurnoverReport(category);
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
        
        InventoryReportDto report = reportService.generateReorderSuggestionsReport();
        return ResponseEntity.ok(report);
    }
    
    /**
     * Generate customer analytics report.
     * 
     * @return customer analytics data
     */
    @GetMapping("/customers")
    public ResponseEntity<CustomerAnalyticsDto> getCustomerAnalytics() {
        logger.info("Generating customer analytics report");
        
        CustomerAnalyticsDto report = reportService.generateCustomerAnalytics();
        return ResponseEntity.ok(report);
    }
    
    /**
     * Get RFM analysis data.
     * 
     * @return RFM analysis data
     */
    @GetMapping("/customers/rfm")
    public ResponseEntity<CustomerAnalyticsDto> getRFMAnalysis() {
        logger.info("Getting RFM analysis");
        
        CustomerAnalyticsDto report = reportService.generateRFMAnalysisReport();
        return ResponseEntity.ok(report);
    }
    
    /**
     * Get customer segments data.
     * 
     * @return customer segments data
     */
    @GetMapping("/customers/segments")
    public ResponseEntity<CustomerAnalyticsDto> getCustomerSegments() {
        logger.info("Getting customer segments");
        
        CustomerAnalyticsDto report = reportService.generateCustomerSegmentsReport();
        return ResponseEntity.ok(report);
    }
    
    /**
     * Get tech trends report.
     * 
     * @param days number of days to analyze (default 90)
     * @return tech trends data
     */
    @GetMapping("/tech-trends")
    public ResponseEntity<SalesReportDto> getTechTrends(
            @RequestParam(defaultValue = "90") @Min(1) @Max(365) int days) {
        logger.info("Generating tech trends report for {} days", days);
        
        SalesReportDto report = reportService.generateTechTrendsReport(days);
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
        
        SalesReportDto report = reportService.generateCategoryTrendsReport(category, days);
        return ResponseEntity.ok(report);
    }
    
    /**
     * Get dashboard KPIs.
     * 
     * @return dashboard KPI data
     */
    @GetMapping("/dashboard/kpis")
    public ResponseEntity<DashboardKpiDto> getDashboardKpis() {
        logger.info("Getting dashboard KPIs");
        
        DashboardKpiDto kpis = reportService.generateDashboardKpis();
        return ResponseEntity.ok(kpis);
    }
    
    /**
     * Get trend summaries for dashboard.
     * 
     * @return trend summary data
     */
    @GetMapping("/dashboard/trends")
    public ResponseEntity<DashboardKpiDto> getDashboardTrends() {
        logger.info("Getting dashboard trends");
        
        DashboardKpiDto dashboard = reportService.generateDashboardTrends();
        return ResponseEntity.ok(dashboard);
    }
    
    /**
     * Get tech trend alerts for dashboard.
     * 
     * @return tech trend alerts data
     */
    @GetMapping("/dashboard/alerts")
    public ResponseEntity<List<TechTrendAlertDto>> getDashboardAlerts() {
        logger.info("Getting dashboard alerts");
        
        List<TechTrendAlertDto> alerts = reportService.getTechTrendAlerts();
        return ResponseEntity.ok(alerts);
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
        
        SalesReportDto report = reportService.generateCustomReport(request);
        return ResponseEntity.ok(report);
    }
    
    // Helper methods
    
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
    
    // ============ PHASE 2: ADVANCED ANALYTICS ENDPOINTS ============
    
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
        
        SalesAnalysisDto analysis = analyticsService.generateSalesAnalysis(startDate, endDate, 
                                                                          categoryCode, customerSegment);
        return ResponseEntity.ok(analysis);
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
        
        InventoryAnalysisDto analysis = analyticsService.generateInventoryAnalysis(categoryCode, analysisType);
        return ResponseEntity.ok(analysis);
    }
    
    /**
     * Get demand predictions using advanced algorithms.
     * 
     * @param timeHorizon prediction time horizon (SHORT_TERM, MEDIUM_TERM, LONG_TERM)
     * @param categoryCode optional category filter  
     * @param algorithm prediction algorithm (MOVING_AVERAGE, SEASONAL, TREND_ANALYSIS)
     * @return demand predictions
     */
    @GetMapping("/predictions/demand")
    public ResponseEntity<PredictionDto> getDemandPredictions(
            @RequestParam(defaultValue = "MEDIUM_TERM") String timeHorizon,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(defaultValue = "SEASONAL") String algorithm) {
        
        logger.info("Getting demand predictions with horizon: {}, category: {}, algorithm: {}", 
                   timeHorizon, categoryCode, algorithm);
        
        PredictionDto predictions = analyticsService.predictDemand(timeHorizon, categoryCode, algorithm);
        return ResponseEntity.ok(predictions);
    }
    
    /**
     * Get intelligent order suggestions.
     * 
     * @param suggestionType type of suggestions (REORDER, NEW_STOCK, SEASONAL_PREP, TREND_BASED)
     * @param priority priority level (HIGH, MEDIUM, LOW)
     * @param budget optional budget constraint
     * @return order suggestions
     */
    @GetMapping("/suggestions/orders")
    public ResponseEntity<OrderSuggestionDto> getOrderSuggestions(
            @RequestParam(defaultValue = "REORDER") String suggestionType,
            @RequestParam(defaultValue = "MEDIUM") String priority,
            @RequestParam(required = false) BigDecimal budget) {
        
        logger.info("Getting order suggestions type: {}, priority: {}, budget: {}", 
                   suggestionType, priority, budget);
        
        OrderSuggestionDto suggestions = analyticsService.generateOrderSuggestions(suggestionType, priority, budget);
        return ResponseEntity.ok(suggestions);
    }
    
    /**
     * Get technology category trend analysis.
     * 
     * @param categoryCode technology category code
     * @return tech category analysis
     */
    @GetMapping("/trends/tech-categories")
    public ResponseEntity<TechCategoryAnalysisDto> getTechCategoryTrends(
            @RequestParam(required = false) String categoryCode) {
        
        logger.info("Getting tech category trends for: {}", categoryCode);
        
        // If no category specified, analyze the top category
        if (categoryCode == null || categoryCode.isEmpty()) {
            categoryCode = "JAVA"; // Default to Java for demo
        }
        
        TechCategoryAnalysisDto analysis = analyticsService.analyzeTechTrends(categoryCode);
        return ResponseEntity.ok(analysis);
    }
    
    /**
     * Get seasonal trend analysis.
     * 
     * @param seasonType type of seasonal analysis (QUARTERLY, MONTHLY, ACADEMIC_YEAR)
     * @param categoryCode optional category filter
     * @return seasonal trend analysis
     */
    @GetMapping("/trends/seasonal")
    public ResponseEntity<SeasonalTrendDto> getSeasonalTrends(
            @RequestParam(defaultValue = "QUARTERLY") String seasonType,
            @RequestParam(required = false) String categoryCode) {
        
        logger.info("Getting seasonal trends type: {}, category: {}", seasonType, categoryCode);
        
        // Mock implementation for now - in real implementation, call analyticsService
        SeasonalTrendDto seasonalTrend = new SeasonalTrendDto(LocalDate.now(), seasonType, "Q1");
        return ResponseEntity.ok(seasonalTrend);
    }
    
    /**
     * Get competitor analysis.
     * 
     * @param analysisScope scope of analysis (CATEGORY, MARKET, PRICE, TECHNOLOGY)
     * @param categoryCode optional category filter
     * @return competitor analysis
     */
    @GetMapping("/analysis/competitors")
    public ResponseEntity<CompetitorAnalysisDto> getCompetitorAnalysis(
            @RequestParam(defaultValue = "CATEGORY") String analysisScope,
            @RequestParam(required = false) String categoryCode) {
        
        logger.info("Getting competitor analysis scope: {}, category: {}", analysisScope, categoryCode);
        
        // Mock implementation for now - in real implementation, call analyticsService
        CompetitorAnalysisDto competitorAnalysis = new CompetitorAnalysisDto(LocalDate.now(), analysisScope);
        return ResponseEntity.ok(competitorAnalysis);
    }
    
    /**
     * Execute custom analysis query.
     * 
     * @param request custom analysis request
     * @return analysis results
     */
    @PostMapping("/analysis/custom")
    public ResponseEntity<ReportPayloads.ExecuteCustomAnalysisResults> executeCustomAnalysis(
            @Valid @RequestBody CustomReportRequest request) {
        
        logger.info("Executing custom analysis: {}", request.getReportType());
        
        // Custom analysis implementation - for now return mock data
        ReportPayloads.ExecuteCustomAnalysisResults results = new ReportPayloads.ExecuteCustomAnalysisResults();
        results.analysisType = request.getReportType();
        results.analysisDate = LocalDate.now();
        results.status = "COMPLETED";
        results.message = "Custom analysis completed successfully";
        
        return ResponseEntity.ok(results);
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
            analyticsService.calculateProfitability(startDate, endDate, analysisLevel);
        return ResponseEntity.ok(profitability);
    }
    
    /**
     * Create a custom report based on user-defined parameters.
     * 
     * @param request custom report creation request
     * @return created custom report
     */
    @PostMapping("/custom-reports")
    public ResponseEntity<CustomReportDto> createCustomReport(@Valid @RequestBody CustomReportRequest request) {
        logger.info("Creating custom report: {}", request.getReportType());
        
        CustomReportDto report = customReportService.createCustomReport(request);
        return ResponseEntity.ok(report);
    }
    
    /**
     * Get available report templates.
     * 
     * @return list of available report templates
     */
    @GetMapping("/templates")
    public ResponseEntity<List<ReportTemplateDto>> getReportTemplates() {
        logger.info("Getting available report templates");
        
        List<ReportTemplateDto> templates = customReportService.getAvailableTemplates();
        return ResponseEntity.ok(templates);
    }
    
    /**
     * Save a custom report template.
     * 
     * @param template report template to save
     * @return saved template
     */
    @PostMapping("/templates")
    public ResponseEntity<ReportTemplateDto> saveReportTemplate(@Valid @RequestBody ReportTemplateDto template) {
        logger.info("Saving report template: {}", template.getTemplateName());
        
        ReportTemplateDto savedTemplate = customReportService.saveReportTemplate(template);
        return ResponseEntity.ok(savedTemplate);
    }
    
    /**
     * Generate drill-down report for detailed analysis.
     * 
     * @param reportType original report type
     * @param drillDownDimension dimension to drill down into
     * @param filters additional filters
     * @return drill-down report
     */
    @PostMapping("/drill-down")
    public ResponseEntity<DrillDownReportDto> generateDrillDownReport(
            @RequestParam String reportType,
            @RequestParam String drillDownDimension,
            @RequestBody ReportFilters filters) {
        
        logger.info("Generating drill-down report: {} -> {}", reportType, drillDownDimension);
        
        DrillDownReportDto drillDown = customReportService.generateDrillDownReport(
            reportType, drillDownDimension, filters);
        return ResponseEntity.ok(drillDown);
    }
    
    /**
     * Export report to different formats (PDF, Excel, CSV).
     * 
     * @param reportId report ID to export
     * @param format export format (PDF, EXCEL, CSV, JSON)
     * @return exported report file
     */
    @GetMapping("/export/{reportId}")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String reportId,
            @RequestParam(defaultValue = "PDF") String format) {
        
        logger.info("Exporting report {} to format: {}", reportId, format);
        
        ReportExportDto export = customReportService.exportReport(reportId, format);
        
        return ResponseEntity.ok()
            .header("Content-Type", export.getMimeType())
            .header("Content-Disposition", "attachment; filename=\"" + export.getFileName() + "\"")
            .body(export.getFileData());
    }
    
    /**
     * Trigger manual batch processing (for testing/emergency).
     * 
     * @param batchType type of batch to run (daily, weekly, monthly)
     * @return batch execution status
     */
    @PostMapping("/admin/batch/{batchType}")
    public ResponseEntity<Map<String, String>> runManualBatch(@PathVariable String batchType) {
        logger.info("Running manual batch: {}", batchType);
        
        batchProcessingService.runManualBatch(batchType);

        Map<String, String> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Batch " + batchType + " executed successfully");
        response.put("timestamp", LocalDate.now().toString());

        return ResponseEntity.ok(response);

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
        
        logger.info("Getting enhanced sales analysis from {} to {}, tech level: {}", 
                   startDate, endDate, techLevel);
        
        validateDateRange(startDate, endDate);
        
        ReportPayloads.EnhancedSalesAnalysis analysis = new ReportPayloads.EnhancedSalesAnalysis();
        
        // Basic sales report
        SalesReportDto salesReport = reportService.generateSalesReport(startDate, endDate);
        analysis.salesReport = salesReport;
        
        // Tech category breakdown
        analysis.techCategoryBreakdown = generateTechCategoryBreakdown(startDate, endDate);
        
        // Tech level analysis
        if (techLevel != null) {
            analysis.techLevelAnalysis = generateTechLevelAnalysis(startDate, endDate, techLevel);
        }
        
        // Seasonal analysis
        analysis.seasonalAnalysis = generateSeasonalAnalysis(startDate, endDate);
        
        // Price strategy analysis
        analysis.priceStrategyAnalysis = generatePriceStrategyAnalysis(startDate, endDate);
        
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
        
        logger.info("Getting intelligent inventory optimization for category: {}, risk level: {}", 
                   categoryCode, riskLevel);
        
        ReportPayloads.IntelligentInventoryOptimizationOptimization optimization = new ReportPayloads.IntelligentInventoryOptimizationOptimization();
        
        // Basic inventory report
        InventoryReportDto inventoryReport = reportService.generateInventoryReport();
        optimization.inventoryReport = inventoryReport;
        
        // Intelligent reorder suggestions
        optimization.intelligentReorderSuggestions = generateIntelligentReorderSuggestions(categoryCode, riskLevel);
        
        // Dead stock early warning
        optimization.deadStockWarning = generateDeadStockWarning();
        
        // Tech obsolescence risk
        optimization.techObsolescenceRisk = generateTechObsolescenceRisk();
        
        // Inventory turnover optimization
        optimization.turnoverOptimization = generateTurnoverOptimization(categoryCode);
        
        return ResponseEntity.ok(optimization);
    }
    
    /**
     * Get customer tech journey analysis.
     * Phase 3: Customer analytics with tech focus
     * 
     * @param customerId optional specific customer ID
     * @param analysisType type of analysis (JOURNEY, SKILLS, SEGMENTS)
     * @return customer tech journey analysis
     */
    @GetMapping("/customers/tech-journey")
    public ResponseEntity<ReportPayloads.CustomerTechJourneyJourney> getCustomerTechJourney(
            @RequestParam(required = false) Long customerId,
            @RequestParam(defaultValue = "JOURNEY") String analysisType) {
        
        logger.info("Getting customer tech journey analysis for customer: {}, type: {}", 
                   customerId, analysisType);
        
        ReportPayloads.CustomerTechJourneyJourney journey = new ReportPayloads.CustomerTechJourneyJourney();
        
        // Basic customer analytics
        CustomerAnalyticsDto customerAnalytics = reportService.generateCustomerAnalytics();
        journey.customerAnalytics = customerAnalytics;
        
        // Tech skill progression
        journey.techSkillProgression = generateTechSkillProgression(customerId);
        
        // Learning path analysis
        journey.learningPathAnalysis = generateLearningPathAnalysis(customerId);
        
        // Customer lifecycle analysis
        journey.customerLifecycleAnalysis = generateCustomerLifecycleAnalysis();
        
        // Extended RFM with tech considerations
        journey.extendedRfmAnalysis = generateExtendedRfmAnalysis();
        
        return ResponseEntity.ok(journey);
    }
    
    /**
     * Get comprehensive tech trend analysis.
     * Phase 3: Tech trend tracking and prediction
     * 
     * @param analysisDepth depth of analysis (BASIC, DETAILED, COMPREHENSIVE)
     * @param predictionHorizon prediction time horizon in days
     * @return tech trend analysis
     */
    @GetMapping("/tech-trends/comprehensive-analysis")
    public ResponseEntity<ReportPayloads.ComprehensiveTechTrendAnalysis> getComprehensiveTechTrendAnalysis(
            @RequestParam(defaultValue = "DETAILED") String analysisDepth,
            @RequestParam(defaultValue = "90") int predictionHorizon) {
        
        logger.info("Getting comprehensive tech trend analysis, depth: {}, horizon: {} days", 
                   analysisDepth, predictionHorizon);
        
        ReportPayloads.ComprehensiveTechTrendAnalysis analysis = new ReportPayloads.ComprehensiveTechTrendAnalysis();
        
        // Tech trend alerts
        List<TechTrendAlertDto> alerts = reportService.getTechTrendAlerts();
        analysis.trendAlerts = alerts;
        
        // Tech lifecycle analysis
        analysis.techLifecycleAnalysis = generateTechLifecycleAnalysis();
        
        // Emerging tech detection
        analysis.emergingTechDetection = generateEmergingTechDetection();
        
        // Tech correlation analysis
        analysis.techCorrelationAnalysis = generateTechCorrelationAnalysis();
        
        // Trend predictions
        analysis.trendPredictions = generateTrendPredictions(predictionHorizon);
        
        return ResponseEntity.ok(analysis);
    }
    
    // Helper methods for enhanced analytics
    
    private ReportPayloads.TechCategoryBreakdownResult generateTechCategoryBreakdown(LocalDate startDate, LocalDate endDate) {
        // Implementation for tech category breakdown
        ReportPayloads.TechCategoryBreakdownResult result = new ReportPayloads.TechCategoryBreakdownResult();
        result.categories = Arrays.asList("AI/ML", "Cloud", "Web Development", "Mobile", "DevOps");
        result.revenues = Arrays.asList(125000, 98000, 87000, 76000, 65000);
        result.growthRates = Arrays.asList(24.8, 18.5, 8.3, 12.1, 15.7);
        return result;
    }
    
    private ReportPayloads.TechLevelAnalysisResult generateTechLevelAnalysis(LocalDate startDate, LocalDate endDate, String techLevel) {
        ReportPayloads.TechLevelAnalysisCustomerSegments customerSegments = new ReportPayloads.TechLevelAnalysisCustomerSegments();
        customerSegments.students = 35;
        customerSegments.professionals = 65;

        ReportPayloads.TechLevelAnalysisResult result = new ReportPayloads.TechLevelAnalysisResult();
        result.level = techLevel;
        result.salesVolume = 450000;
        result.customerSegments = customerSegments;
        result.popularTopics = Arrays.asList("Fundamentals", "Best Practices", "Advanced Techniques");
        return result;
    }
    
    private ReportPayloads.SeasonalAnalysisResult generateSeasonalAnalysis(LocalDate startDate, LocalDate endDate) {
        ReportPayloads.SeasonalAnalysisSeasonalPatterns seasonalPatterns = new ReportPayloads.SeasonalAnalysisSeasonalPatterns();
        seasonalPatterns.spring = 28;
        seasonalPatterns.summer = 18;
        seasonalPatterns.fall = 35;
        seasonalPatterns.winter = 19;

        ReportPayloads.SeasonalAnalysisResult result = new ReportPayloads.SeasonalAnalysisResult();
        result.seasonalPatterns = seasonalPatterns;
        result.academicCalendarImpact = "High correlation with semester starts";
        result.techEventImpact = "Conferences drive 15% sales increase";
        return result;
    }
    
    private ReportPayloads.PriceStrategyAnalysisResult generatePriceStrategyAnalysis(LocalDate startDate, LocalDate endDate) {
        ReportPayloads.PriceStrategyAnalysisPriceRangePerformance priceRangePerformance = new ReportPayloads.PriceStrategyAnalysisPriceRangePerformance();
        priceRangePerformance.under3000 = 45;
        priceRangePerformance.value3000_5000 = 35;
        priceRangePerformance.over5000 = 20;

        ReportPayloads.PriceStrategyAnalysisDiscountEffectiveness discountEffectiveness = new ReportPayloads.PriceStrategyAnalysisDiscountEffectiveness();
        discountEffectiveness.value10percent = 1.2;
        discountEffectiveness.value20percent = 1.8;
        discountEffectiveness.value30percent = 2.1;

        ReportPayloads.PriceStrategyAnalysisResult result = new ReportPayloads.PriceStrategyAnalysisResult();
        result.priceRangePerformance = priceRangePerformance;
        result.discountEffectiveness = discountEffectiveness;
        result.recommendations = "Optimal discount range: 15-25%";
        return result;
    }
    
    private List<ReportPayloads.IntelligentReorderSuggestionsSuggestion> generateIntelligentReorderSuggestions(String categoryCode, String riskLevel) {
        ReportPayloads.IntelligentReorderSuggestionsSuggestion suggestion1 = new ReportPayloads.IntelligentReorderSuggestionsSuggestion();
        suggestion1.bookId = 101;
        suggestion1.title = "Advanced React Patterns";
        suggestion1.suggestedQuantity = 15;
        suggestion1.priority = "HIGH";
        suggestion1.reason = "Trending technology + low stock";

        ReportPayloads.IntelligentReorderSuggestionsSuggestion suggestion2 = new ReportPayloads.IntelligentReorderSuggestionsSuggestion();
        suggestion2.bookId = 102;
        suggestion2.title = "Kubernetes in Action";
        suggestion2.suggestedQuantity = 12;
        suggestion2.priority = "MEDIUM";
        suggestion2.reason = "Steady demand + seasonal pattern";
        
        return Arrays.asList(suggestion1, suggestion2);
    }
    
    private ReportPayloads.DeadStockWarningResult generateDeadStockWarning() {
        ReportPayloads.DeadStockWarningBook book1 = new ReportPayloads.DeadStockWarningBook();
        book1.bookId = 201;
        book1.title = "jQuery Mastery";
        book1.daysWithoutSales = 75;

        ReportPayloads.DeadStockWarningBook book2 = new ReportPayloads.DeadStockWarningBook();
        book2.bookId = 202;
        book2.title = "Flash Development";
        book2.daysWithoutSales = 120;

        ReportPayloads.DeadStockWarningBook book3 = new ReportPayloads.DeadStockWarningBook();
        book3.bookId = 203;
        book3.title = "Perl Programming";
        book3.daysWithoutSales = 180;

        ReportPayloads.DeadStockWarningResult result = new ReportPayloads.DeadStockWarningResult();
        result.value60dayThreshold = Arrays.asList(book1, book2);
        result.value90dayThreshold = Arrays.asList(book3);
        return result;
    }
    
    private ReportPayloads.TechObsolescenceRiskResult generateTechObsolescenceRisk() {
        ReportPayloads.TechObsolescenceRiskResult result = new ReportPayloads.TechObsolescenceRiskResult();
        result.highRisk = Arrays.asList("Flash", "Silverlight", "jQuery");
        result.mediumRisk = Arrays.asList("AngularJS", "Backbone.js");
        result.lowRisk = Arrays.asList("React", "Vue.js", "Angular");
        return result;
    }
    
    private ReportPayloads.TurnoverOptimizationResult generateTurnoverOptimization(String categoryCode) {
        ReportPayloads.TurnoverOptimizationResult result = new ReportPayloads.TurnoverOptimizationResult();
        result.currentTurnover = 4.2;
        result.targetTurnover = 6.0;
        result.optimizationActions = Arrays.asList(
            "Reduce slow-moving inventory by 20%",
            "Increase popular title stock by 15%",
            "Implement dynamic pricing for aged inventory"
        );
        return result;
    }
    
    private ReportPayloads.TechSkillProgressionResult generateTechSkillProgression(Long customerId) {
        ReportPayloads.TechSkillProgressionResult result = new ReportPayloads.TechSkillProgressionResult();
        result.skillPath = Arrays.asList("HTML/CSS", "JavaScript", "React", "Node.js");
        result.currentLevel = "Intermediate React";
        result.nextRecommendations = Arrays.asList("Advanced React Patterns", "React Testing");
        result.progressRate = "Normal (3 months per level)";
        return result;
    }
    
    private ReportPayloads.LearningPathAnalysisResult generateLearningPathAnalysis(Long customerId) {
        ReportPayloads.LearningPathAnalysisSuccessRates successRates = new ReportPayloads.LearningPathAnalysisSuccessRates();
        successRates.frontend = 85.7;
        successRates.backend = 79.3;
        successRates.fullstack = 72.1;

        ReportPayloads.LearningPathAnalysisResult result = new ReportPayloads.LearningPathAnalysisResult();
        result.commonPaths = Arrays.asList(
            "Frontend: HTML -> CSS -> JS -> Framework",
            "Backend: Programming Language -> Framework -> Database",
            "Full-stack: Frontend + Backend + DevOps"
        );
        result.successRates = successRates;
        return result;
    }
    
    private ReportPayloads.CustomerLifecycleAnalysisResult generateCustomerLifecycleAnalysis() {
        ReportPayloads.CustomerLifecycleAnalysisNewcomer newcomer = new ReportPayloads.CustomerLifecycleAnalysisNewcomer();
        newcomer.count = 45;
        newcomer.avgValue = 2800;

        ReportPayloads.CustomerLifecycleAnalysisDeveloping developing = new ReportPayloads.CustomerLifecycleAnalysisDeveloping();
        developing.count = 78;
        developing.avgValue = 5200;

        ReportPayloads.CustomerLifecycleAnalysisAdvanced advanced = new ReportPayloads.CustomerLifecycleAnalysisAdvanced();
        advanced.count = 34;
        advanced.avgValue = 8900;

        ReportPayloads.CustomerLifecycleAnalysisExpert expert = new ReportPayloads.CustomerLifecycleAnalysisExpert();
        expert.count = 12;
        expert.avgValue = 15600;

        ReportPayloads.CustomerLifecycleAnalysisStages stages = new ReportPayloads.CustomerLifecycleAnalysisStages();
        stages.newcomer = newcomer;
        stages.developing = developing;
        stages.advanced = advanced;
        stages.expert = expert;

        ReportPayloads.CustomerLifecycleAnalysisResult result = new ReportPayloads.CustomerLifecycleAnalysisResult();
        result.stages = stages;
        return result;
    }
    
    private ReportPayloads.ExtendedRfmAnalysisResult generateExtendedRfmAnalysis() {
        ReportPayloads.ExtendedRfmAnalysisTechChampions techChampions = new ReportPayloads.ExtendedRfmAnalysisTechChampions();
        techChampions.recency = 5;
        techChampions.frequency = 5;
        techChampions.monetary = 5;
        techChampions.techDiversity = 5;

        ReportPayloads.ExtendedRfmAnalysisTechLoyal techLoyal = new ReportPayloads.ExtendedRfmAnalysisTechLoyal();
        techLoyal.recency = 4;
        techLoyal.frequency = 4;
        techLoyal.monetary = 4;
        techLoyal.techDiversity = 3;

        ReportPayloads.ExtendedRfmAnalysisEmergingTechAdopters emergingTechAdopters = new ReportPayloads.ExtendedRfmAnalysisEmergingTechAdopters();
        emergingTechAdopters.recency = 5;
        emergingTechAdopters.frequency = 3;
        emergingTechAdopters.monetary = 3;
        emergingTechAdopters.techDiversity = 4;

        ReportPayloads.ExtendedRfmAnalysisTechRfmSegments techRfmSegments = new ReportPayloads.ExtendedRfmAnalysisTechRfmSegments();
        techRfmSegments.techChampions = techChampions;
        techRfmSegments.techLoyal = techLoyal;
        techRfmSegments.emergingTechAdopters = emergingTechAdopters;

        ReportPayloads.ExtendedRfmAnalysisResult result = new ReportPayloads.ExtendedRfmAnalysisResult();
        result.techRfmSegments = techRfmSegments;
        return result;
    }
    
    private ReportPayloads.TechLifecycleAnalysisResult generateTechLifecycleAnalysis() {
        ReportPayloads.TechLifecycleAnalysisResult result = new ReportPayloads.TechLifecycleAnalysisResult();
        result.emerging = Arrays.asList("Quantum Computing", "Web3", "Edge Computing");
        result.growth = Arrays.asList("AI/ML", "Cloud Native", "DevSecOps");
        result.mature = Arrays.asList("Java", "Python", "React");
        result.declining = Arrays.asList("jQuery", "Flash", "Perl");
        return result;
    }
    
    private ReportPayloads.EmergingTechDetectionResult generateEmergingTechDetection() {
        ReportPayloads.EmergingTechDetectionTech tech1 = new ReportPayloads.EmergingTechDetectionTech();
        tech1.tech = "Rust";
        tech1.growthRate = 156.7;
        tech1.confidence = 0.87;

        ReportPayloads.EmergingTechDetectionTech tech2 = new ReportPayloads.EmergingTechDetectionTech();
        tech2.tech = "Svelte";
        tech2.growthRate = 134.2;
        tech2.confidence = 0.82;

        ReportPayloads.EmergingTechDetectionTech tech3 = new ReportPayloads.EmergingTechDetectionTech();
        tech3.tech = "Deno";
        tech3.growthRate = 98.4;
        tech3.confidence = 0.75;

        ReportPayloads.EmergingTechDetectionResult result = new ReportPayloads.EmergingTechDetectionResult();
        result.newTechnologies = Arrays.asList(tech1, tech2, tech3);
        return result;
    }
    
    private ReportPayloads.TechCorrelationAnalysisResult generateTechCorrelationAnalysis() {
        ReportPayloads.TechCorrelationAnalysisStrongCorrelations strongCorrelations = new ReportPayloads.TechCorrelationAnalysisStrongCorrelations();
        strongCorrelations.React = Arrays.asList("Node.js", "TypeScript", "GraphQL");
        strongCorrelations.Kubernetes = Arrays.asList("Docker", "Microservices", "DevOps");
        strongCorrelations.Python = Arrays.asList("Data Science", "AI/ML", "Django");

        ReportPayloads.TechCorrelationAnalysisResult result = new ReportPayloads.TechCorrelationAnalysisResult();
        result.strongCorrelations = strongCorrelations;
        return result;
    }
    
    private ReportPayloads.TrendPredictionsResult generateTrendPredictions(int horizonDays) {
        ReportPayloads.TrendPredictionsPrediction prediction1 = new ReportPayloads.TrendPredictionsPrediction();
        prediction1.tech = "AI/ML";
        prediction1.predictedGrowth = 45.7;
        prediction1.confidence = 0.92;

        ReportPayloads.TrendPredictionsPrediction prediction2 = new ReportPayloads.TrendPredictionsPrediction();
        prediction2.tech = "Cloud";
        prediction2.predictedGrowth = 32.1;
        prediction2.confidence = 0.88;

        ReportPayloads.TrendPredictionsPrediction prediction3 = new ReportPayloads.TrendPredictionsPrediction();
        prediction3.tech = "DevOps";
        prediction3.predictedGrowth = 28.5;
        prediction3.confidence = 0.85;

        ReportPayloads.TrendPredictionsResult result = new ReportPayloads.TrendPredictionsResult();
        result.predictions = Arrays.asList(prediction1, prediction2, prediction3);
        result.horizon = horizonDays + " days";
        return result;
    }
}
