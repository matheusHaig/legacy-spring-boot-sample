package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TypedPayloadContractTest {
    private IntelligentOrderingService intelligentOrderingService;

    private OrderConstraintService orderConstraintService;
    private OptimalStockCalculatorService stocks;
    private DemandForecastService forecasts;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        intelligentOrderingService = mock(IntelligentOrderingService.class);
        orderConstraintService = mock(OrderConstraintService.class);
        stocks = mock(OptimalStockCalculatorService.class);
        forecasts = mock(DemandForecastService.class);
        mvc = MockMvcBuilders.standaloneSetup(new OptimizationController(stocks, intelligentOrderingService, orderConstraintService),
            new ForecastController(forecasts)).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void integerJsonIdsAreDecodedAsLongsAndDefaultOrderTypeIsPreserved() throws Exception {
        mvc.perform(post("/api/v1/optimization/order-suggestions")
                .contentType(MediaType.APPLICATION_JSON).content("{\"bookIds\":[1,2]}"))
            .andExpect(status().isOk());
        verify(intelligentOrderingService).generateOrderSuggestions(List.of(1L, 2L), "OPTIMIZED");
    }

    @Test
    void decimalBudgetIsNotConvertedThroughDouble() throws Exception {
        mvc.perform(post("/api/v1/optimization/constraint-optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookIds\":[1],\"maxBudget\":123456789.123456789}"))
            .andExpect(status().isOk());
        var request = ArgumentCaptor.forClass(ConstraintOptimizationRequest.class);
        verify(orderConstraintService).optimizeWithConstraints(request.capture());
        assertEquals(List.of(1L), request.getValue().bookIds);
        assertEquals(new BigDecimal("123456789.123456789"), request.getValue().maxBudget);
    }

    @Test
    void missingBookIdsAreRejectedBeforeCallingDomainLogic() throws Exception {
        mvc.perform(post("/api/v1/optimization/order-suggestions")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        verifyNoInteractions(intelligentOrderingService, orderConstraintService);
    }

    @Test
    void forecastResponseContainsBookIdRatherThanJpaEntity() throws Exception {
        var book = new Book("9781234567890", "Java");
        book.setId(5L);
        var date = LocalDate.of(2027, 1, 1);
        when(forecasts.generateForecast(5L, date, 3))
            .thenReturn(List.of(new DemandForecast(book, date, 8, "ENSEMBLE", 0.9)));
        mvc.perform(post("/api/v1/forecasts/demand/generate")
                .param("bookId", "5").param("forecastDate", date.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].bookId").value(5))
            .andExpect(jsonPath("$[0].predictedDemand").value(8))
            .andExpect(jsonPath("$[0].book").doesNotExist());
    }
}
