package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.exception.GlobalExceptionHandler;
import com.techbookstore.app.repository.AggregationCacheRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.concurrent.CompletableFuture;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiErrorHandlingTest {
    private static final String INTERNAL_DETAIL = "jdbc:postgresql://private-db password=secret";
    private MockMvc mvc;
    private AdvancedInventoryService inventoryService;
    private IntegratedInventoryAnalysisService analysisService;
    private BatchProcessingService batchService;
    private CustomerReportService customerReportService;

    private DashboardReportService dashboardReportService;

    private InventoryReportService inventoryReportService;

    private SalesReportService salesReportService;
    private AggregationCacheRepository reportCache;

    @BeforeEach
    void setUp() {
        inventoryService = mock(AdvancedInventoryService.class);
        analysisService = mock(IntegratedInventoryAnalysisService.class);
        batchService = mock(BatchProcessingService.class);
        salesReportService = mock(SalesReportService.class);
        inventoryReportService = mock(InventoryReportService.class);
        customerReportService = mock(CustomerReportService.class);
        dashboardReportService = mock(DashboardReportService.class);
        reportCache = mock(AggregationCacheRepository.class);
        InventoryController inventory = new InventoryController(inventoryService);
        IntegratedInventoryController integrated = new IntegratedInventoryController(analysisService);
        Object[] reports = {inventory, integrated, new SalesReportController(salesReportService, mock(SalesAnalyticsService.class), new EnhancedSalesReportService(salesReportService)),
            new InventoryReportController(inventoryReportService, mock(InventoryAnalyticsService.class), new InventoryOptimizationReportService(inventoryReportService)),
            new CustomerReportController(customerReportService, new CustomerJourneyReportService(customerReportService)),
            new DashboardReportController(dashboardReportService),
            new DemandPlanningReportController(mock(DemandPlanningAnalysisService.class)),
            new CustomReportController(new CustomReportService(reportCache, salesReportService,
                inventoryReportService, customerReportService, dashboardReportService),
                mock(ReportTemplateService.class), mock(ReportDrillDownService.class), mock(ReportExportService.class)),
            new ReportBatchController(batchService)};
        mvc = MockMvcBuilders.standaloneSetup(reports)
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @ParameterizedTest
    @CsvSource({
        "transfer, /api/v1/inventory/transfers",
        "reserve, /api/v1/inventory/reservations",
        "release, /api/v1/inventory/reservations/1",
        "barcode, /api/v1/inventory/barcode-scan",
        "batch, /api/v1/reports/admin/batch/daily",
        "custom, /api/v1/reports/custom-reports",
        "custom-cache, /api/v1/reports/custom-reports",
        "analysis, /api/v1/inventory/integrated/comprehensive-analysis",
        "dashboard, /api/v1/inventory/integrated/realtime-dashboard",
        "async, /api/v1/inventory/integrated/batch-optimization"
    })
    void unexpectedFailuresUseSafeStandardResponse(String operation, String path) throws Exception {
        RuntimeException failure = new RuntimeException(INTERNAL_DETAIL);
        switch (operation) {
            case "transfer" -> when(inventoryService.transferStock(any())).thenThrow(failure);
            case "reserve" -> when(inventoryService.reserveStock(any())).thenThrow(failure);
            case "release" -> doThrow(failure).when(inventoryService).releaseReservation(1L);
            case "barcode" -> when(inventoryService.processBarcodeScanned(any(), any())).thenThrow(failure);
            case "batch" -> doThrow(failure).when(batchService).runManualBatch("daily");
            case "custom" -> when(salesReportService.generateSalesReport(any(), any())).thenThrow(failure);
            case "custom-cache" -> when(reportCache.save(any())).thenThrow(failure);
            case "analysis" -> when(analysisService.executeIntegratedAnalysis(any())).thenThrow(failure);
            case "dashboard" -> when(analysisService.generateRealtimeDashboardData(any())).thenThrow(failure);
            case "async" -> when(analysisService.executeAsyncIntegratedAnalysis(any()))
                .thenReturn(CompletableFuture.failedFuture(failure));
            default -> throw new AssertionError(operation);
        }
        MockHttpServletRequestBuilder request = "release".equals(operation) ? delete(path) : post(path);
        var response = mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content("{\"reportType\":\"SALES\"}"));
        if ("async".equals(operation)) {
            var pending = response.andExpect(request().asyncStarted()).andReturn();
            response = mvc.perform(asyncDispatch(pending));
        }
        response
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
            .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(content().string(not(containsString(INTERNAL_DETAIL))));
    }
}
