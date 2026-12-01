package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.Arrays;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InventoryOptimizationReportService {

    private static final Logger logger = LoggerFactory.getLogger(InventoryOptimizationReportService.class);

    private final InventoryReportService inventoryReportService;

    public InventoryOptimizationReportService(InventoryReportService inventoryReportService) {
        this.inventoryReportService = inventoryReportService;
    }

    public ReportPayloads.IntelligentInventoryOptimizationOptimization generateIntelligentInventoryOptimization(String categoryCode, String riskLevel) {

        logger.info("Getting intelligent inventory optimization for category: {}, risk level: {}",
                   categoryCode, riskLevel);

        ReportPayloads.IntelligentInventoryOptimizationOptimization optimization = new ReportPayloads.IntelligentInventoryOptimizationOptimization();

        // Basic inventory report
        InventoryReportDto inventoryReport = inventoryReportService.generateInventoryReport();
        optimization.inventoryReport = inventoryReport;

        // Intelligent reorder suggestions
        optimization.intelligentReorderSuggestions = generateIntelligentReorderSuggestions(categoryCode, riskLevel);

        // Dead stock early warning
        optimization.deadStockWarning = generateDeadStockWarning();

        // Tech obsolescence risk
        optimization.techObsolescenceRisk = generateTechObsolescenceRisk();

        // Inventory turnover optimization
        optimization.turnoverOptimization = generateTurnoverOptimization(categoryCode);

        return optimization;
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
}
