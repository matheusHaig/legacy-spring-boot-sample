package com.techbookstore.app.integration;

import com.techbookstore.app.dto.CustomReportRequest;
import com.techbookstore.app.dto.SalesReportDto;
import com.techbookstore.app.entity.AggregationCache;
import com.techbookstore.app.repository.AggregationCacheRepository;
import com.techbookstore.app.service.EnhancedSalesReportService;
import com.techbookstore.app.service.SalesReportService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
@ActiveProfiles("test")
class SalesReportCacheIntegrationTest {
    @Autowired private AggregationCacheRepository cacheRepository;
    @Autowired private EnhancedSalesReportService enhancedSalesReportService;
    @SpyBean private SalesReportService salesReportService;

    private final LocalDate endDate = LocalDate.now();
    private final LocalDate startDate = endDate.minusDays(97);
    private final String revenueKey = "revenue_" + startDate + "_" + endDate;
    private final String ordersKey = "orders_" + startDate + "_" + endDate;
    private Long revenueId;
    private Long ordersId;

    @BeforeEach
    void expireCache() {
        revenueId = cacheRepository.saveAndFlush(new AggregationCache(
            revenueKey, "1.00", LocalDateTime.now().minusHours(1))).getId();
        ordersId = cacheRepository.saveAndFlush(new AggregationCache(
            ordersKey, "1", LocalDateTime.now().minusHours(1))).getId();

        // No test-wide transaction: the extracted entrypoints must open a writable one.
        doAnswer(invocation -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            return invocation.callRealMethod();
        }).when(salesReportService).generateSalesReport(startDate, endDate);
    }

    @AfterEach
    void removeCache() {
        cacheRepository.deleteAllById(List.of(revenueId, ordersId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sales", "tech-trends", "custom", "enhanced"})
    void refreshesExpiredRowsInPlaceAcrossExtractedEntrypoints(String entrypoint) {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        SalesReportDto report = switch (entrypoint) {
            case "sales" -> salesReportService.generateSalesReport(startDate, endDate);
            case "tech-trends" -> salesReportService.generateTechTrendsReport(97);
            case "custom" -> {
                CustomReportRequest request = new CustomReportRequest();
                request.setReportType("SALES");
                request.setStartDate(startDate);
                request.setEndDate(endDate);
                yield salesReportService.generateCustomReport(request);
            }
            case "enhanced" -> enhancedSalesReportService.generateEnhancedSalesAnalysis(
                startDate, endDate, null).salesReport;
            default -> throw new AssertionError(entrypoint);
        };

        AggregationCache revenue = cacheRepository.findByCacheKey(revenueKey).orElseThrow();
        AggregationCache orders = cacheRepository.findByCacheKey(ordersKey).orElseThrow();
        assertAll(
            () -> assertEquals(new BigDecimal("45000.00"), report.getTotalRevenue()),
            () -> assertEquals(125, report.getTotalOrders()),
            () -> assertEquals(revenueId, revenue.getId()),
            () -> assertEquals(ordersId, orders.getId()),
            () -> assertEquals(report.getTotalRevenue(), new BigDecimal(revenue.getValueData())),
            () -> assertEquals(report.getTotalOrders(), Integer.valueOf(orders.getValueData())),
            () -> assertTrue(revenue.getExpiresAt().isAfter(LocalDateTime.now())),
            () -> assertTrue(orders.getExpiresAt().isAfter(LocalDateTime.now())),
            () -> assertFalse(TransactionSynchronizationManager.isActualTransactionActive())
        );
    }
}
