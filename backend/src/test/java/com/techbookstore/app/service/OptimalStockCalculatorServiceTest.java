package com.techbookstore.app.service;

import com.techbookstore.app.dto.OptimalStockDto;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OptimalStockCalculatorServiceTest {

    private final BookRepository books = mock(BookRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);

    private final OptimalStockCalculatorService service = spy(
        new OptimalStockCalculatorService(
            mock(OptimalStockSettingsRepository.class),
            books,
            mock(InventoryRepository.class),
            orders,
            mock(DemandForecastService.class),
            mock(TechObsolescenceAnalysisService.class),
            mock(SeasonalAnalysisService.class)
        )
    );

    @Test
    void bulkCalculationPreservesInputOrderAndDuplicates() {
        var first = new OptimalStockDto();
        var second = new OptimalStockDto();

        doReturn(first).when(service).calculateOptimalStock(1L);
        doReturn(second).when(service).calculateOptimalStock(2L);

        assertEquals(
            List.of(second, first, second),
            service.calculateOptimalStocks(List.of(2L, 1L, 2L))
        );

        verify(service, times(2)).calculateOptimalStock(2L);
        verify(service).calculateOptimalStock(1L);
        assertTrue(service.calculateOptimalStocks(List.of()).isEmpty());
    }

    @Test
    void simpleSuggestionsKeepOnlyReorderAndUnderstockInInputOrder() {
        String[] statuses = {
            "OPTIMAL", "UNDERSTOCK", "OVERSTOCK", "REORDER_NEEDED", null
        };

        var stocks = new ArrayList<OptimalStockDto>();

        for (int i = 0; i < statuses.length; i++) {
            var stock = new OptimalStockDto();
            stock.setStockStatus(statuses[i]);
            stocks.add(stock);

            doReturn(stock).when(service)
                .calculateOptimalStock((long) i + 1);
        }

        assertEquals(
            List.of(stocks.get(1), stocks.get(3)),
            service.getOrderSuggestions(List.of(1L, 2L, 3L, 4L, 5L))
        );

        assertTrue(service.getOrderSuggestions(List.of()).isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-10"})
    void invalidPricesUseMinimumEoq(String price) {
        var book = book(price);
        var order = new Order();

        order.getOrderItems().add(
            new OrderItem(order, book, 120, BigDecimal.TEN)
        );

        when(orders.findByOrderDateBetween(any(), any()))
            .thenReturn(List.of(order));

        var result = assertDoesNotThrow(
            () -> service.calculateOptimalStock(1L)
        );

        assertEquals(1, result.getEconomicOrderQuantity());
        assertTrue(result.getRecommendedOrderQuantity() > 0);

        if ("0".equals(price)) {
            assertEquals(new BigDecimal("0.00"), result.getEstimatedCost());
            assertEquals(new BigDecimal("0.00"), result.getEstimatedRevenue());
        } else {
            assertNull(result.getEstimatedCost());
            assertNull(result.getEstimatedRevenue());
        }
    }

    @Test
    void noSalesHistoryUsesMinimumStockAndFiniteEstimates() {
        book("50");

        var result = assertDoesNotThrow(
            () -> service.calculateOptimalStock(1L)
        );

        assertEquals(1, result.getEconomicOrderQuantity());
        assertEquals(1, result.getSafetyStock());
        assertEquals(1, result.getReorderPoint());
        assertEquals("REORDER_NEEDED", result.getStockStatus());

        assertEquals(
            BigDecimal.valueOf(result.getRecommendedOrderQuantity())
                .multiply(new BigDecimal("35.00")),
            result.getEstimatedCost()
        );
    }

    @Test
    void validPricePreservesEoqAndFinancialCalculations() {
        var book = book("50");
        var order = new Order();

        order.getOrderItems().add(
            new OrderItem(order, book, 120, new BigDecimal("50"))
        );

        when(orders.findByOrderDateBetween(any(), any()))
            .thenReturn(List.of(order));

        var result = service.calculateOptimalStock(1L);

        assertEquals(31, result.getEconomicOrderQuantity());
        assertEquals(4, result.getSafetyStock());
        assertEquals(9, result.getReorderPoint());

        var quantity = BigDecimal.valueOf(
            result.getRecommendedOrderQuantity()
        );

        assertEquals(
            quantity.multiply(new BigDecimal("35.00")),
            result.getEstimatedCost()
        );

        assertEquals(
            quantity.multiply(new BigDecimal("50.00")),
            result.getEstimatedRevenue()
        );
    }

    private Book book(String price) {
        var book = new Book("9781234567890", "Regression");
        book.setId(1L);
        book.setSellingPrice(
            price == null ? null : new BigDecimal(price)
        );

        when(books.findById(1L)).thenReturn(Optional.of(book));

        return book;
    }
}