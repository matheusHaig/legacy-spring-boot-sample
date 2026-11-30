package com.techbookstore.app.service;

import com.techbookstore.app.dto.OptimalStockDto;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OptimalStockCalculatorServiceTest {
    private final OptimalStockCalculatorService service = spy(new OptimalStockCalculatorService(
        mock(OptimalStockSettingsRepository.class), mock(BookRepository.class),
        mock(InventoryRepository.class), mock(OrderRepository.class)));

    @Test
    void bulkCalculationPreservesInputOrderAndDuplicates() {
        var first = new OptimalStockDto();
        var second = new OptimalStockDto();
        doReturn(first).when(service).calculateOptimalStock(1L);
        doReturn(second).when(service).calculateOptimalStock(2L);
        assertEquals(List.of(second, first, second), service.calculateOptimalStocks(List.of(2L, 1L, 2L)));
        verify(service, times(2)).calculateOptimalStock(2L);
        verify(service).calculateOptimalStock(1L);
        assertTrue(service.calculateOptimalStocks(List.of()).isEmpty());
    }

    @Test
    void simpleSuggestionsKeepOnlyReorderAndUnderstockInInputOrder() {
        String[] statuses = {"OPTIMAL", "UNDERSTOCK", "OVERSTOCK", "REORDER_NEEDED", null};
        var stocks = new java.util.ArrayList<OptimalStockDto>();
        for (int i = 0; i < statuses.length; i++) {
            var stock = new OptimalStockDto();
            stock.setStockStatus(statuses[i]);
            stocks.add(stock);
            doReturn(stock).when(service).calculateOptimalStock((long) i + 1);
        }
        assertEquals(List.of(stocks.get(1), stocks.get(3)), service.getOrderSuggestions(List.of(1L,2L,3L,4L,5L)));
        assertTrue(service.getOrderSuggestions(List.of()).isEmpty());
    }
}
