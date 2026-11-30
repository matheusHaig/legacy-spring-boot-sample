package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.dto.*;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.Arrays;
import com.techbookstore.app.dto.TechCategoryAnalysisDto;
import com.techbookstore.app.service.TechTrendAnalysisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Tech Trend Analysis
 * 技術トレンド分析のRESTコントローラ
 */
@RestController
@RequestMapping("/api/v1/tech-trends")
@Validated
public class TechTrendController {

    private static final Logger logger = LoggerFactory.getLogger(TechTrendController.class);

    private final TechTrendAnalysisService techTrendAnalysisService;
    private final DashboardReportService dashboardReportService;

    private final SalesReportService salesReportService;
    private final TechTrendReportService techTrendReportService;

    public TechTrendController(
            TechTrendAnalysisService techTrendAnalysisService,
            DashboardReportService dashboardReportService,
            SalesReportService salesReportService,
            TechTrendReportService techTrendReportService) {
        this.dashboardReportService = dashboardReportService;
        this.salesReportService = salesReportService;
        this.techTrendReportService = techTrendReportService;
        this.techTrendAnalysisService = techTrendAnalysisService;
    }

    /**
     * Get comprehensive tech trend report
     * 技術トレンド総合レポート
     */
    @GetMapping("/report")
    public ResponseEntity<TechTrendPayloads.TechTrendReport> getTechTrendReport() {
        logger.info("Getting comprehensive tech trend report");
        TechTrendPayloads.TechTrendReport report = techTrendAnalysisService.generateTechTrendReport();
        return ResponseEntity.ok(report);
    }

    /**
     * Get detailed analysis for specific tech category
     * 特定技術カテゴリの詳細分析
     */
    @GetMapping("/categories/{categoryCode}/analysis")
    public ResponseEntity<TechCategoryAnalysisDto> getCategoryAnalysis(@PathVariable String categoryCode) {
        logger.info("Getting analysis for tech category: {}", categoryCode);
        TechCategoryAnalysisDto analysis = techTrendAnalysisService.analyzeTechCategoryTrends(categoryCode);
        return ResponseEntity.ok(analysis);
    }

    /**
     * Get emerging technologies
     * 新興技術検出結果
     */
    @GetMapping("/emerging")
    public ResponseEntity<List<TechTrendPayloads.EmergingTechnology>> getEmergingTechnologies() {
        logger.info("Getting emerging technologies");
        List<TechTrendPayloads.EmergingTechnology> emergingTech = techTrendAnalysisService.findEmergingTechnologies();
        return ResponseEntity.ok(emergingTech);
    }

    /**
     * Get technology correlation matrix
     * 技術関連性マトリックス
     */
    @GetMapping("/correlations")
    public ResponseEntity<TechTrendPayloads.TechnologyCorrelations> getTechnologyCorrelations(
            @RequestParam(value = "minCorrelation", defaultValue = "0.3") Double minCorrelation) {
        logger.info("Getting technology correlations with minimum correlation: {}", minCorrelation);
        TechTrendPayloads.TechnologyCorrelations correlations = techTrendAnalysisService.generateTechnologyCorrelations();
        return ResponseEntity.ok(correlations);
    }

    /**
     * Get technology lifecycle distribution
     * 技術ライフサイクル分布
     */
    @GetMapping("/lifecycle-distribution")
    public ResponseEntity<TechTrendPayloads.LifecycleDistribution> getLifecycleDistribution() {
        logger.info("Getting technology lifecycle distribution");
        TechTrendPayloads.LifecycleDistribution distribution = techTrendAnalysisService.generateLifecycleDistribution();
        return ResponseEntity.ok(distribution);
    }

    /**
     * Get investment recommendations
     * 技術投資推奨
     */
    @GetMapping("/investment-recommendations")
    public ResponseEntity<List<TechTrendPayloads.InvestmentRecommendation>> getInvestmentRecommendations(
            @RequestParam(value = "limit", defaultValue = "10") Integer limit) {
        logger.info("Getting investment recommendations with limit: {}", limit);
        List<TechTrendPayloads.InvestmentRecommendation> recommendations = techTrendAnalysisService.generateInvestmentRecommendations();

        // Apply limit if specified
        if (limit != null && limit > 0 && recommendations.size() > limit) {
            recommendations = recommendations.subList(0, limit);
        }

        return ResponseEntity.ok(recommendations);
    }

    /**
     * Health check endpoint for tech trend service
     * 技術トレンドサービスのヘルスチェック
     */
    @GetMapping("/health")
    public ResponseEntity<TechTrendPayloads.HealthStatus> healthCheck() {
        TechTrendPayloads.HealthStatus health = new TechTrendPayloads.HealthStatus();
        health.status = "OK";
        health.service = "TechTrendAnalysisService";
        health.timestamp = System.currentTimeMillis();
        return ResponseEntity.ok(health);
    }
    /**
     * Get tech trends report.
     *
     * @param days number of days to analyze (default 90)
     * @return tech trends data
     */
    @GetMapping
    public ResponseEntity<SalesReportDto> getTechTrends(
            @RequestParam(defaultValue = "90") @Min(1) @Max(365) int days) {
        logger.info("Generating tech trends report for {} days", days);

        SalesReportDto report = salesReportService.generateTechTrendsReport(days);
        return ResponseEntity.ok(report);
    }

    /**
     * Get technology category trend analysis.
     *
     * @param categoryCode technology category code
     * @return tech category analysis
     */
    @GetMapping("/category-trends")
    public ResponseEntity<TechCategoryAnalysisDto> getTechCategoryTrends(
            @RequestParam(required = false) String categoryCode) {

        logger.info("Getting tech category trends for: {}", categoryCode);

        // If no category specified, analyze the top category
        if (categoryCode == null || categoryCode.isEmpty()) {
            categoryCode = "JAVA"; // Default to Java for demo
        }

        TechCategoryAnalysisDto analysis = techTrendReportService.analyzeTechTrends(categoryCode);
        return ResponseEntity.ok(analysis);
    }

    /**
     * Get comprehensive tech trend analysis.
     * Phase 3: Tech trend tracking and prediction
     *
     * @param analysisDepth depth of analysis (BASIC, DETAILED, COMPREHENSIVE)
     * @param predictionHorizon prediction time horizon in days
     * @return tech trend analysis
     */
    @GetMapping("/comprehensive-analysis")
    public ResponseEntity<ReportPayloads.ComprehensiveTechTrendAnalysis> getComprehensiveTechTrendAnalysis(
            @RequestParam(defaultValue = "DETAILED") String analysisDepth,
            @RequestParam(defaultValue = "90") int predictionHorizon) {

        logger.info("Getting comprehensive tech trend analysis, depth: {}, horizon: {} days",
                   analysisDepth, predictionHorizon);

        ReportPayloads.ComprehensiveTechTrendAnalysis analysis = new ReportPayloads.ComprehensiveTechTrendAnalysis();

        // Tech trend alerts
        List<TechTrendAlertDto> alerts = dashboardReportService.getTechTrendAlerts();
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
