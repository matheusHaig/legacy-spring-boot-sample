package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class CustomReportController {

    private static final Logger logger = LoggerFactory.getLogger(CustomReportController.class);

    private final CustomReportService customReportService;
    private final ReportTemplateService reportTemplateService;
    private final ReportDrillDownService reportDrillDownService;
    private final ReportExportService reportExportService;

    public CustomReportController(
            CustomReportService customReportService,
            ReportTemplateService reportTemplateService,
            ReportDrillDownService reportDrillDownService,
            ReportExportService reportExportService) {
        this.customReportService = customReportService;
        this.reportTemplateService = reportTemplateService;
        this.reportDrillDownService = reportDrillDownService;
        this.reportExportService = reportExportService;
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

        List<ReportTemplateDto> templates = reportTemplateService.getAvailableTemplates();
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

        ReportTemplateDto savedTemplate = reportTemplateService.saveReportTemplate(template);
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

        DrillDownReportDto drillDown = reportDrillDownService.generateDrillDownReport(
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

        ReportExportDto export = reportExportService.exportReport(reportId, format);

        return ResponseEntity.ok()
            .header("Content-Type", export.getMimeType())
            .header("Content-Disposition", "attachment; filename=\"" + export.getFileName() + "\"")
            .body(export.getFileData());
    }
}
