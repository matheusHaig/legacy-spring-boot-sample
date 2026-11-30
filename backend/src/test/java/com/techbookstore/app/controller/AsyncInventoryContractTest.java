package com.techbookstore.app.controller;

import com.techbookstore.app.dto.IntegratedAnalysisResult;
import com.techbookstore.app.exception.*;
import com.techbookstore.app.service.IntegratedInventoryAnalysisService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AsyncInventoryContractTest {
    @ParameterizedTest
    @ValueSource(strings = {"comprehensive-analysis", "batch-optimization"})
    void releasesServletThreadWhileAnalysisIsStillPending(String endpoint) throws Exception {
        var pending = new CompletableFuture<IntegratedAnalysisResult>();
        MockMvc mvc = mvc(pending);
        var request = assertTimeoutPreemptively(Duration.ofSeconds(2), () ->
            mvc.perform(post("/api/v1/inventory/integrated/" + endpoint)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"asyncExecution\":true}"))
                .andExpect(request().asyncStarted()).andReturn());
        assertFalse(pending.isDone());
        var result = new IntegratedAnalysisResult();
        result.setAnalysisId("ASYNC-1");
        result.setStatus("COMPLETED");
        pending.complete(result);
        mvc.perform(asyncDispatch(request)).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"comprehensive-analysis", "batch-optimization"})
    void propagatesAsynchronousDomainErrorsToStandardHandler(String endpoint) throws Exception {
        var pending = new CompletableFuture<IntegratedAnalysisResult>();
        MockMvc mvc = mvc(pending);
        var request = mvc.perform(post("/api/v1/inventory/integrated/" + endpoint)
                .contentType(MediaType.APPLICATION_JSON).content("{\"asyncExecution\":true}"))
            .andExpect(request().asyncStarted()).andReturn();
        pending.completeExceptionally(new BookNotFoundException(5L));
        mvc.perform(asyncDispatch(request)).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"));
    }

    private MockMvc mvc(CompletableFuture<IntegratedAnalysisResult> pending) {
        var service = mock(IntegratedInventoryAnalysisService.class);
        when(service.executeAsyncIntegratedAnalysis(any())).thenReturn(pending);
        return MockMvcBuilders.standaloneSetup(new IntegratedInventoryController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }
}
