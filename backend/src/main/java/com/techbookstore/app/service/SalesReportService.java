package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.AggregationCache;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
@Transactional(readOnly = true)
public class SalesReportService {

    private static final Logger logger = LoggerFactory.getLogger(SalesReportService.class);

    private final AggregationCacheRepository cacheRepository;

    public SalesReportService(AggregationCacheRepository cacheRepository) {
        this.cacheRepository = cacheRepository;
    }

    /**
     * Generate sales report for the specified date range.
     */
    @Transactional(readOnly = false)
    public SalesReportDto generateSalesReport(LocalDate startDate, LocalDate endDate) {
        logger.info("Generating sales report from {} to {}", startDate, endDate);

        // Calculate basic metrics
        BigDecimal totalRevenue = calculateTotalRevenue(startDate, endDate);
        Integer totalOrders = calculateTotalOrders(startDate, endDate);
        BigDecimal averageOrderValue = totalOrders > 0 ?
            totalRevenue.divide(new BigDecimal(totalOrders), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        // Create report
        SalesReportDto report = new SalesReportDto(startDate, endDate, totalRevenue, totalOrders, averageOrderValue);

        // Add trends (simplified for now - using mock data)
        report.setTrends(generateSalesTrends(startDate, endDate));

        // Add rankings (simplified for now - using mock data)
        report.setRankings(generateSalesRankings(null, 10));

        // Add breakdown
        report.setBreakdown(generateSalesBreakdown(startDate, endDate));

        return report;
    }

    private BigDecimal calculateTotalRevenue(LocalDate startDate, LocalDate endDate) {
        // Check cache first
        String cacheKey = "revenue_" + startDate + "_" + endDate;
        Optional<AggregationCache> cached = cacheRepository.findByCacheKey(cacheKey);

        if (cached.isPresent() &&
            cached.get().getExpiresAt().isAfter(LocalDateTime.now())) {
            // Return cached value if less than 1 hour old
            return new BigDecimal(cached.get().getValueData());
        }

        // Simplified calculation - in production would query order repository
        BigDecimal revenue = new BigDecimal("45000.00");

        // Cache the result
        AggregationCache cache = cached.orElseGet(() ->new AggregationCache(cacheKey, revenue.toString(), LocalDateTime.now().plusHours(1)));
        cache.setValueData(revenue.toString());
        cache.setExpiresAt(LocalDateTime.now().plusHours(1));
        cacheRepository.save(cache);

        return revenue;
    }

    private Integer calculateTotalOrders(LocalDate startDate, LocalDate endDate) {
        // Check cache first
        String cacheKey = "orders_" + startDate + "_" + endDate;
        Optional<AggregationCache> cached = cacheRepository.findByCacheKey(cacheKey);

        if (cached.isPresent() &&
            cached.get().getExpiresAt().isAfter(LocalDateTime.now())) {
            return Integer.valueOf(cached.get().getValueData());
        }

        // Simplified calculation - in production would query order repository
        Integer orders = 125;

        // Cache the result
        AggregationCache cache = cached.orElseGet(() -> new AggregationCache(cacheKey, orders.toString(), LocalDateTime.now().plusHours(1)));
        cache.setValueData(orders.toString());
        cache.setExpiresAt(LocalDateTime.now().plusHours(1));
        cacheRepository.save(cache);

        return orders;
    }

    private List<SalesReportDto.SalesTrendItem> generateSalesTrends(LocalDate startDate, LocalDate endDate) {
        List<SalesReportDto.SalesTrendItem> trends = new ArrayList<>();
        // Generate sample trend data
        LocalDate current = startDate;
        while (!current.isAfter(endDate) && trends.size() < 30) {
            trends.add(new SalesReportDto.SalesTrendItem(
                current,
                new BigDecimal(1500 + (int)(Math.random() * 1000)),
                4 + (int)(Math.random() * 8)
            ));
            current = current.plusDays(1);
        }
        return trends;
    }

    private SalesReportDto.SalesBreakdown generateSalesBreakdown(LocalDate startDate, LocalDate endDate) {
        return new SalesReportDto.SalesBreakdown(
            new BigDecimal("28000.00"), // Online
            new BigDecimal("12000.00"), // Walk-in
            new BigDecimal("5000.00")   // Phone
        );
    }

    /**
     * Generate sales trend report for the specified date range.
     */
    public SalesReportDto generateSalesTrendReport(LocalDate startDate, LocalDate endDate) {
        logger.info("Generating sales trend report from {} to {}", startDate, endDate);

        SalesReportDto report = new SalesReportDto();
        report.setStartDate(startDate);
        report.setEndDate(endDate);
        report.setTrends(generateSalesTrends(startDate, endDate));

        return report;
    }

    /**
     * Generate sales ranking report with optional category filter.
     */
    public SalesReportDto generateSalesRankingReport(String category, int limit) {
        logger.info("Generating sales ranking report for category: {}, limit: {}", category, limit);

        SalesReportDto report = new SalesReportDto();
        report.setRankings(generateSalesRankings(category, limit));

        return report;
    }

    /**
     * Generate tech trends report.
     */
    @Transactional(readOnly = false)
    public SalesReportDto generateTechTrendsReport(int days) {
        logger.info("Generating tech trends report for {} days", days);

        LocalDate startDate = LocalDate.now().minusDays(days);
        LocalDate endDate = LocalDate.now();

        return generateSalesReport(startDate, endDate);
    }

    /**
     * Generate category trends report.
     */
    public SalesReportDto generateCategoryTrendsReport(String category, int days) {
        logger.info("Generating category trends report for {} over {} days", category, days);

        LocalDate startDate = LocalDate.now().minusDays(days);
        LocalDate endDate = LocalDate.now();

        SalesReportDto report = new SalesReportDto();
        report.setStartDate(startDate);
        report.setEndDate(endDate);
        report.setTrends(generateSalesTrends(startDate, endDate));

        return report;
    }

    /**
     * Generate custom report based on request parameters.
     */
    @Transactional(readOnly = false)
    public SalesReportDto generateCustomReport(CustomReportRequest request) {
        logger.info("Generating custom report of type: {}", request.getReportType());

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now().minusDays(30);
        LocalDate endDate = request.getEndDate() != null ? request.getEndDate() : LocalDate.now();

        return generateSalesReport(startDate, endDate);
    }

    private List<SalesReportDto.SalesRankingItem> generateSalesRankings(String category, int limit) {
        List<SalesReportDto.SalesRankingItem> allRankings = Arrays.asList(
            new SalesReportDto.SalesRankingItem("Java", "Javaプログラミング入門", new BigDecimal("8640.00"), 3, 1),
            new SalesReportDto.SalesRankingItem("Spring", "Spring Boot実践ガイド", new BigDecimal("8100.00"), 2, 2),
            new SalesReportDto.SalesRankingItem("React", "React開発現場のテクニック", new BigDecimal("6840.00"), 2, 3),
            new SalesReportDto.SalesRankingItem("Python", "Python機械学習プログラミング", new BigDecimal("7560.00"), 2, 4),
            new SalesReportDto.SalesRankingItem("AWS", "AWSクラウド設計・構築ガイド", new BigDecimal("6480.00"), 2, 5)
        );

        return allRankings.stream()
                .filter(item -> category == null || item.getCategory().equalsIgnoreCase(category))
                .limit(limit)
                .collect(Collectors.toList());
    }
}
