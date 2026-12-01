package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.OptimalStockSettings;
import com.techbookstore.app.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OptimizationControllerTest {
    private OptimalStockCalculatorService stocks;
    private IntelligentOrderingService intelligentOrderingService;

    private OrderConstraintService orderConstraintService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        stocks = mock(OptimalStockCalculatorService.class);
        intelligentOrderingService = mock(IntelligentOrderingService.class);
        orderConstraintService = mock(OrderConstraintService.class);
        mvc = MockMvcBuilders.standaloneSetup(new OptimizationController(stocks, intelligentOrderingService, orderConstraintService))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void constraintSummarySerializesServiceResultWithoutRecalculation() throws Exception {
        var analysis = new OptimizationPayloads.ConstraintAnalysis();
        analysis.totalBooksNeedingReorder = 2;
        analysis.totalEstimatedCost = 12.34;
        analysis.totalEstimatedRevenue = 25.67;
        analysis.estimatedProfit = 13.33;
        analysis.statusBreakdown = Map.of("reorderNeeded",1L,"understock",1L);
        analysis.recommendations = List.of("Service recommendation");
        when(orderConstraintService.getConstraintAnalysis()).thenReturn(analysis);
        mvc.perform(get("/api/v1/optimization/constraint-analysis")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalBooksNeedingReorder").value(2))
            .andExpect(jsonPath("$.totalEstimatedCost").value(12.34))
            .andExpect(jsonPath("$.totalEstimatedRevenue").value(25.67))
            .andExpect(jsonPath("$.estimatedProfit").value(13.33))
            .andExpect(jsonPath("$.statusBreakdown.reorderNeeded").value(1))
            .andExpect(jsonPath("$.statusBreakdown.understock").value(1))
            .andExpect(jsonPath("$.recommendations[0]").value("Service recommendation"));
        verifyNoInteractions(stocks);
    }

    @ParameterizedTest
    @CsvSource({"bulk-calculate,false", "order-suggestions-simple,true"})
    void bulkEndpointsUseTheirRespectiveServiceOperations(String endpoint, boolean suggestions) throws Exception {
        var result = stock();
        if (suggestions) {
            when(stocks.getOrderSuggestions(List.of(1L,2L))).thenReturn(List.of(result));
        } else {
            when(stocks.calculateOptimalStocks(List.of(1L,2L))).thenReturn(List.of(result));
        }
        mvc.perform(post("/api/v1/optimization/" + endpoint).contentType(MediaType.APPLICATION_JSON).content("[1,2]"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].bookId").value(1))
            .andExpect(jsonPath("$[0].stockStatus").value("UNDERSTOCK"));
        verifyNoInteractions(intelligentOrderingService, orderConstraintService);
    }

    @Test
    void optimalStockAndReorderEndpointsKeepResponses() throws Exception {
        when(stocks.calculateOptimalStock(1L)).thenReturn(stock());
        when(stocks.getBooksNeedingReorder()).thenReturn(List.of(stock()));
        mvc.perform(get("/api/v1/optimization/optimal-stock/1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.bookId").value(1));
        mvc.perform(get("/api/v1/optimization/reorder-needed")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].bookId").value(1));
    }

    @Test
    void savingSettingsPreservesDtoShape() throws Exception {
        var book = new Book("9781234567890","Java");
        book.setId(1L);
        var settings = new OptimalStockSettings(book, 20, 10, 3, 17);
        when(stocks.saveOptimalStockSettings(any())).thenReturn(settings);
        mvc.perform(post("/api/v1/optimization/optimal-stock").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":1,\"optimalStockLevel\":20,\"reorderPoint\":10,\"safetyStock\":3,\"economicOrderQuantity\":17}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.bookId").value(1))
            .andExpect(jsonPath("$.economicOrderQuantity").value(17));
    }

    @Test
    void optimizationReturnsServiceSelection() throws Exception {
        var result = new OptimizationResult();
        result.setSelectedBooks(List.of(stock()));
        result.setTotalItems(7);
        when(orderConstraintService.optimizeWithConstraints(any())).thenReturn(result);
        mvc.perform(post("/api/v1/optimization/constraint-optimize").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookIds\":[1,2],\"maxBudget\":1000,\"maxItems\":7,\"priorityFocus\":\"PROFIT\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(7))
            .andExpect(jsonPath("$.selectedBooks[0].bookId").value(1));
        var request = org.mockito.ArgumentCaptor.forClass(ConstraintOptimizationRequest.class);
        verify(orderConstraintService).optimizeWithConstraints(request.capture());
        org.junit.jupiter.api.Assertions.assertEquals(7, request.getValue().maxItems);
        org.junit.jupiter.api.Assertions.assertEquals("PROFIT", request.getValue().priorityFocus);
        verifyNoInteractions(stocks);
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"{}", "{\"bookIds\":[]}", "{\"bookIds\":[1],\"maxBudget\":-1}"})
    void invalidOptimizationInputNeverCallsServices(String json) throws Exception {
        mvc.perform(post("/api/v1/optimization/constraint-optimize").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(stocks, intelligentOrderingService, orderConstraintService);
    }

    private OptimalStockDto stock() {
        var stock = new OptimalStockDto();
        stock.setBookId(1L);
        stock.setStockStatus("UNDERSTOCK");
        return stock;
    }
}
