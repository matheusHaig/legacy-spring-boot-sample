package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class DashboardReportController {

    private static final Logger logger = LoggerFactory.getLogger(DashboardReportController.class);

    private final DashboardReportService dashboardReportService;

    public DashboardReportController(DashboardReportService dashboardReportService) {
        this.dashboardReportService = dashboardReportService;
    }

    /**
     * Get dashboard KPIs.
     *
     * @return dashboard KPI data
     */
    @GetMapping("/dashboard/kpis")
    public ResponseEntity<DashboardKpiDto> getDashboardKpis() {
        logger.info("Getting dashboard KPIs");

        DashboardKpiDto kpis = dashboardReportService.generateDashboardKpis();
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

        DashboardKpiDto dashboard = dashboardReportService.generateDashboardTrends();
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

        List<TechTrendAlertDto> alerts = dashboardReportService.getTechTrendAlerts();
        return ResponseEntity.ok(alerts);
    }
}
