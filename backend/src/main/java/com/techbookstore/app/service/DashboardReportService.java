package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardReportService {

    private static final Logger logger = LoggerFactory.getLogger(DashboardReportService.class);

    private final CustomerRepository customerRepository;
    private final BookRepository bookRepository;

    public DashboardReportService(CustomerRepository customerRepository, BookRepository bookRepository) {
        this.customerRepository = customerRepository;
        this.bookRepository = bookRepository;
    }

    /**
     * Generate dashboard KPIs.
     */
    public DashboardKpiDto generateDashboardKpis() {
        logger.info("Generating dashboard KPIs");

        LocalDate reportDate = LocalDate.now();
        DashboardKpiDto dashboard = new DashboardKpiDto(reportDate);

        // Revenue KPIs
        DashboardKpiDto.RevenueKpis revenueKpis = new DashboardKpiDto.RevenueKpis(
            new BigDecimal("2500.00"), // Today
            new BigDecimal("18000.00"), // Week
            new BigDecimal("75000.00"), // Month
            new BigDecimal("900000.00"), // Year
            12.5 // Growth %
        );
        dashboard.setRevenue(revenueKpis);

        // Order KPIs
        DashboardKpiDto.OrderKpis orderKpis = new DashboardKpiDto.OrderKpis(
            8, // Today
            45, // Week
            180, // Month
            new BigDecimal("420.00"), // AOV
            8.3 // Growth %
        );
        dashboard.setOrders(orderKpis);

        // Customer KPIs
        Integer totalCustomers = Math.toIntExact(customerRepository.count());
        DashboardKpiDto.CustomerKpis customerKpis = new DashboardKpiDto.CustomerKpis(
            totalCustomers,
            15, // New this month
            totalCustomers - 5, // Active
            85.2, // Retention %
            5.8 // Growth %
        );
        dashboard.setCustomers(customerKpis);

        // Inventory KPIs
        Integer totalProducts = Math.toIntExact(bookRepository.count());
        DashboardKpiDto.InventoryKpis inventoryKpis = new DashboardKpiDto.InventoryKpis(
            totalProducts,
            5, // Low stock
            2, // Out of stock
            new BigDecimal("150000.00"), // Total value
            4.2 // Turnover
        );
        dashboard.setInventory(inventoryKpis);

        // Tech Trend KPIs (tech bookstore specific)
        DashboardKpiDto.TechTrendKpis techTrendKpis = calculateTechTrendKpis();
        dashboard.setTechTrends(techTrendKpis);

        // Trends
        dashboard.setTrends(generateTrendSummaries());

        return dashboard;
    }

    private List<DashboardKpiDto.TrendSummary> generateTrendSummaries() {
        return Arrays.asList(
            new DashboardKpiDto.TrendSummary("Revenue", "Month", 12.5, "UP"),
            new DashboardKpiDto.TrendSummary("Orders", "Month", 8.3, "UP"),
            new DashboardKpiDto.TrendSummary("Customers", "Month", 5.8, "UP"),
            new DashboardKpiDto.TrendSummary("AOV", "Month", 4.2, "UP")
        );
    }

    /**
     * Generate dashboard trends report.
     */
    public DashboardKpiDto generateDashboardTrends() {
        logger.info("Generating dashboard trends report");

        DashboardKpiDto dashboard = generateDashboardKpis();

        // Enhanced trends with tech-specific metrics
        List<DashboardKpiDto.TrendSummary> techTrends = Arrays.asList(
            new DashboardKpiDto.TrendSummary("AI/ML Sales", "Month", 24.8, "UP"),
            new DashboardKpiDto.TrendSummary("Cloud Revenue", "Month", 18.5, "UP"),
            new DashboardKpiDto.TrendSummary("Web Dev Books", "Month", 8.3, "UP"),
            new DashboardKpiDto.TrendSummary("Legacy Tech", "Month", -12.1, "DOWN"),
            new DashboardKpiDto.TrendSummary("Innovation Index", "Month", 4.2, "UP")
        );

        dashboard.setTrends(techTrends);
        return dashboard;
    }

    /**
     * Calculate tech trend KPIs specific to technical bookstore.
     */
    private DashboardKpiDto.TechTrendKpis calculateTechTrendKpis() {
        // Tech bookstore specific trend calculations
        // In a real implementation, this would query actual data from database
        return new DashboardKpiDto.TechTrendKpis(
            "AI/Machine Learning", // Top rising tech
            24.8, // Rising growth %
            "jQuery", // Top falling tech
            -15.3, // Falling decline %
            3, // Emerging tech count
            2, // Obsolete tech count
            new BigDecimal("8.5"), // Tech category diversity index
            92.4 // Innovation index
        );
    }

    /**
     * Generate tech trend alerts for the dashboard.
     */
    public List<TechTrendAlertDto> getTechTrendAlerts() {
        logger.info("Generating tech trend alerts");

        List<TechTrendAlertDto> alerts = new ArrayList<>();

        // Sample alerts for tech bookstore
        alerts.add(new TechTrendAlertDto(
            "AI/Machine Learning",
            "RISING",
            "HIGH",
            "AI/機械学習関連書籍の売上が急上昇中（+24.8%）",
            new BigDecimal("12500.00"),
            24.8,
            LocalDate.now(),
            "在庫拡充を検討してください"
        ));

        alerts.add(new TechTrendAlertDto(
            "React",
            "LOW_STOCK",
            "MEDIUM",
            "React関連書籍の在庫が少なくなっています",
            new BigDecimal("8400.00"),
            null,
            LocalDate.now(),
            "発注が必要です"
        ));

        alerts.add(new TechTrendAlertDto(
            "jQuery",
            "FALLING",
            "LOW",
            "jQuery関連書籍の需要が減少傾向（-15.3%）",
            new BigDecimal("3200.00"),
            -15.3,
            LocalDate.now(),
            "在庫調整を検討してください"
        ));

        return alerts;
    }
}
