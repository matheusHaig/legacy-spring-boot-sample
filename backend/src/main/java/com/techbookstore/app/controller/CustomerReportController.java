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
public class CustomerReportController {

    private static final Logger logger = LoggerFactory.getLogger(CustomerReportController.class);

    private final CustomerReportService customerReportService;
    private final CustomerJourneyReportService customerJourneyReportService;

    public CustomerReportController(
            CustomerReportService customerReportService,
            CustomerJourneyReportService customerJourneyReportService) {
        this.customerReportService = customerReportService;
        this.customerJourneyReportService = customerJourneyReportService;
    }

    /**
     * Generate customer analytics report.
     *
     * @return customer analytics data
     */
    @GetMapping("/customers")
    public ResponseEntity<CustomerAnalyticsDto> getCustomerAnalytics() {
        logger.info("Generating customer analytics report");

        CustomerAnalyticsDto report = customerReportService.generateCustomerAnalytics();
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

        CustomerAnalyticsDto report = customerReportService.generateRFMAnalysisReport();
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

        CustomerAnalyticsDto report = customerReportService.generateCustomerSegmentsReport();
        return ResponseEntity.ok(report);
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
        return ResponseEntity.ok(customerJourneyReportService.generateCustomerTechJourney(customerId, analysisType));
    }
}
