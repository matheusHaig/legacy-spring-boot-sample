package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.Inventory;
import com.techbookstore.app.exception.*;
import com.techbookstore.app.service.AdvancedInventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class InventoryControllerTest {
    @Mock private AdvancedInventoryService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new InventoryController(service))
            .setMessageConverters(new org.springframework.http.converter.json.MappingJackson2HttpMessageConverter(
                org.springframework.http.converter.json.Jackson2ObjectMapperBuilder.json().build()
                    .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void shouldReturnUpdatedStockAndSaleDate_whenSaleSucceeds() throws Exception {
        var inventory = inventory(6, 5, 3);
        inventory.setLastSoldDate(LocalDate.of(2026, 11, 30));
        when(service.sellStock(2L, 4, null)).thenReturn(inventory);
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":4}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.storeStock").value(6))
            .andExpect(jsonPath("$.warehouseStock").value(5))
            .andExpect(jsonPath("$.reservedCount").value(3))
            .andExpect(jsonPath("$.availableStock").value(8))
            .andExpect(jsonPath("$.lastSoldDate").value("2026-11-30"));
        verify(service).sellStock(2L, 4, null);
    }

    @ParameterizedTest
    @CsvSource({"2,8,0,5", "10,0,8,3"})
    void shouldExposeInsufficientStockAsBadRequest(int store, int warehouse, int reserved, int quantity) throws Exception {
        when(service.sellStock(2L, quantity, null)).thenThrow(new InsufficientInventoryException(
            "Java", quantity, Math.min(store, store + warehouse - reserved)));
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":" + quantity + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INSUFFICIENT_INVENTORY"));
    }

    @Test
    void shouldReturnNotFound_whenSellingBookWithoutInventory() throws Exception {
        when(service.sellStock(2L, 4, null)).thenThrow(new InventoryNotFoundException(2L));
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":4}"))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"));
    }

    @ParameterizedTest
    @CsvSource({"0", "-1", "null"})
    void shouldRejectInvalidQuantity_beforeCallingService(String quantity) throws Exception {
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":" + quantity + "}"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void shouldReturnConflict_withoutExposingPersistenceDetails() throws Exception {
        when(service.sellStock(2L, 4, null)).thenThrow(new OptimisticLockingFailureException("internal database details"));
        mvc.perform(post("/api/v1/inventory/sell").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":4}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE"))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("internal database details"))));
    }

    @ParameterizedTest
    @CsvSource({"/api/v1/inventory,all", "/api/v1/inventory/alerts,alerts", "/api/v1/inventory/out-of-stock,empty"})
    void queryEndpointsMapServiceResults(String path, String query) throws Exception {
        var result = List.of(inventory(0, 0, 0));
        switch (query) {
            case "all" -> when(service.getAllInventory()).thenReturn(result);
            case "alerts" -> when(service.getInventoryAlerts()).thenReturn(result);
            case "empty" -> when(service.getOutOfStockItems()).thenReturn(result);
        }
        mvc.perform(get(path)).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].bookId").value(2)).andExpect(jsonPath("$[0].totalStock").value(0));
    }

    @Test
    void singleInventoryMapsServiceResult() throws Exception {
        when(service.getInventoryByBookId(2L)).thenReturn(inventory(10, 5, 3));
        mvc.perform(get("/api/v1/inventory/2")).andExpect(status().isOk())
            .andExpect(jsonPath("$.bookId").value(2)).andExpect(jsonPath("$.availableStock").value(12));
    }

    @Test
    void receiveDelegatesQuantityAndLocation() throws Exception {
        when(service.receiveStock(any())).thenReturn(inventory(14, 5, 0));
        mvc.perform(post("/api/v1/inventory/receive").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"quantity\":4,\"location\":\"STORE\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.storeStock").value(14));
        var request = ArgumentCaptor.forClass(ReceiveStockRequest.class);
        verify(service).receiveStock(request.capture());
        assertEquals(2L, request.getValue().getBookId());
        assertEquals(4, request.getValue().getQuantity());
        assertEquals("STORE", request.getValue().getLocation());
    }

    @Test
    void adjustmentDelegatesBothStockLevels() throws Exception {
        when(service.adjustStock(any())).thenReturn(inventory(7, 9, 0));
        mvc.perform(put("/api/v1/inventory/adjust").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":2,\"storeStock\":7,\"warehouseStock\":9}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.storeStock").value(7))
            .andExpect(jsonPath("$.warehouseStock").value(9));
        var request = ArgumentCaptor.forClass(AdjustStockRequest.class);
        verify(service).adjustStock(request.capture());
        assertEquals(2L, request.getValue().getBookId());
        assertEquals(7, request.getValue().getStoreStock());
        assertEquals(9, request.getValue().getWarehouseStock());
    }

    private Inventory inventory(int store, int warehouse, int reserved) {
        var book = new Book("9781234567890", "Java");
        book.setId(2L);
        var inventory = new Inventory(book);
        inventory.setStoreStock(store);
        inventory.setWarehouseStock(warehouse);
        inventory.setReservedCount(reserved);
        return inventory;
    }
}
