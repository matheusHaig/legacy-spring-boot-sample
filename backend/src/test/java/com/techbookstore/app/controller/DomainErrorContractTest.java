package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.exception.*;
import com.techbookstore.app.exception.GlobalExceptionHandler;
import com.techbookstore.app.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DomainErrorContractTest {
    private MockMvc mvc;
    private AdvancedInventoryService inventoryService;
    private CustomReportService customReportService;

    private ReportDrillDownService reportDrillDownService;

    private ReportExportService reportExportService;

    private ReportTemplateService reportTemplateService;

    @BeforeEach
    void setUp() {
        inventoryService = mock(AdvancedInventoryService.class);
        when(inventoryService.getInventoryByBookId(1L)).thenThrow(new InventoryNotFoundException(1L));
        when(inventoryService.receiveStock(any())).thenThrow(new InventoryNotFoundException(1L));
        when(inventoryService.adjustStock(any())).thenThrow(new InventoryNotFoundException(1L));
        doThrow(new ReservationNotFoundException(1L)).when(inventoryService).releaseReservation(1L);
        when(inventoryService.processBarcodeScanned(any(), any()))
            .thenThrow(new UnsupportedOperationException("Barcode scanning not yet implemented"));
        var inventory = new InventoryController(inventoryService);
        var books = mock(BookService.class);
        when(books.getBookById(1L)).thenThrow(new BookNotFoundException(1L));
        when(books.getBookByIsbn("9781234567890"))
            .thenThrow(new BookNotFoundException("Book not found with ISBN: 9781234567890"));
        when(books.updateBook(eq(1L), any())).thenThrow(new BookNotFoundException(1L));
        doThrow(new BookNotFoundException(1L)).when(books).deleteBook(1L);
        var customers = mock(CustomerService.class);
        when(customers.getCustomerById(1L)).thenThrow(new CustomerNotFoundException(1L));
        var techService = new TechTrendAnalysisService(mock(TechCategoryRepository.class), mock(TechTrendAnalysisRepository.class), mock(TechRelationshipRepository.class));
        customReportService = mock(CustomReportService.class);
        reportTemplateService = mock(ReportTemplateService.class);
        reportDrillDownService = mock(ReportDrillDownService.class);
        reportExportService = mock(ReportExportService.class);
        mvc = MockMvcBuilders.standaloneSetup(
            new BookController(books), new CustomerController(customers),
            new OrderController(mock(OrderResponseService.class)), inventory, new TechTrendController(techService, mock(DashboardReportService.class), mock(SalesReportService.class), mock(TechTrendReportService.class)),
            new SalesReportController(mock(SalesReportService.class), mock(SalesAnalyticsService.class), new EnhancedSalesReportService(mock(SalesReportService.class))),
            new InventoryReportController(mock(InventoryReportService.class), mock(InventoryAnalyticsService.class), new InventoryOptimizationReportService(mock(InventoryReportService.class))),
            new CustomerReportController(mock(CustomerReportService.class), new CustomerJourneyReportService(mock(CustomerReportService.class))),
            new DashboardReportController(mock(DashboardReportService.class)),
            new DemandPlanningReportController(mock(DemandPlanningAnalysisService.class)),
            new CustomReportController(customReportService, reportTemplateService, reportDrillDownService, reportExportService),
            new ReportBatchController(mock(BatchProcessingService.class)))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /api/v1/books/1, BOOK_NOT_FOUND",
        "GET, /api/v1/books/isbn/9781234567890, BOOK_NOT_FOUND",
        "PUT, /api/v1/books/1, BOOK_NOT_FOUND",
        "DELETE, /api/v1/books/1, BOOK_NOT_FOUND",
        "GET, /api/v1/customers/1, CUSTOMER_NOT_FOUND",
        "GET, /api/v1/orders/1, ORDER_NOT_FOUND",
        "GET, /api/v1/orders/number/MISSING, ORDER_NOT_FOUND",
        "GET, /api/v1/inventory/1, INVENTORY_NOT_FOUND",
        "POST, /api/v1/inventory/receive, INVENTORY_NOT_FOUND",
        "PUT, /api/v1/inventory/adjust, INVENTORY_NOT_FOUND",
        "DELETE, /api/v1/inventory/reservations/1, RESERVATION_NOT_FOUND",
        "GET, /api/v1/tech-trends/categories/MISSING/analysis, TECH_CATEGORY_NOT_FOUND"
    })
    void missingResourcesReturnStructuredNotFound(String method, String path, String code) throws Exception {
        var request = switch (method) {
            case "GET" -> get(path);
            case "POST" -> post(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            default -> throw new AssertionError(method);
        };
        mvc.perform(request.contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":1,\"isbn13\":\"9781234567890\",\"title\":\"Java\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value(code))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void inactiveReservationReturnsDomainError() throws Exception {
        doThrow(new IllegalArgumentException("Reservation is not active"))
            .when(inventoryService).releaseReservation(1L);

        mvc.perform(delete("/api/v1/inventory/reservations/1"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
        verify(inventoryService).releaseReservation(1L);
    }

    @Test
    void unsupportedBarcodeOperationKeepsBadRequestWithSafeBody() throws Exception {
        mvc.perform(post("/api/v1/inventory/barcode-scan")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("OPERATION_NOT_SUPPORTED"))
            .andExpect(jsonPath("$.message").value("This operation is not supported"));
    }

    @Test
    void failedExportReturnsStructuredServerError() throws Exception {
        when(reportExportService.exportReport("report-1", "PDF"))
            .thenThrow(new IllegalStateException("Internal export failure"));

        mvc.perform(get("/api/v1/reports/export/report-1"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @Test
    void malformedJsonReturnsSafeBadRequest() throws Exception {
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
            .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void invalidPathTypeReturnsSafeBadRequest() throws Exception {
        mvc.perform(get("/api/v1/books/not-a-number"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"))
            .andExpect(jsonPath("$.message").value("Request contains an invalid value"));
    }

    @ParameterizedTest
    @CsvSource({"sortBy,unknown", "sortDir,sideways", "status,INVALID", "type,INVALID"})
    void invalidOrderParametersReturnBadRequest(String parameter, String value) throws Exception {
        mvc.perform(get("/api/v1/orders").param(parameter, value))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }

}
