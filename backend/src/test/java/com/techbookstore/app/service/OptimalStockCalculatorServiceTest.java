package com.techbookstore.app.service;

import com.techbookstore.app.dto.OptimalStockDto;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OptimalStockCalculatorServiceTest {

    private final BookRepository books = mock(BookRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final InventoryRepository inventories = mock(InventoryRepository.class);

    private final OptimalStockCalculatorService service = new OptimalStockCalculatorService(
            mock(OptimalStockSettingsRepository.class),
            books,
            inventories,
            orders
    );

    @Test
    void bulkCalculationPreservesInputOrderAndDuplicates() {
        var first = new Book("9781234567890", "First");
        first.setId(1L);
        var second = new Book("9781234567891", "Second");
        second.setId(2L);
        when(books.findWithPublisherByIdIn(List.of(2L, 1L))).thenReturn(List.of(first, second));

        assertEquals(
            List.of(2L, 1L, 2L),
            service.calculateOptimalStocks(List.of(2L, 1L, 2L)).stream().map(OptimalStockDto::getBookId).toList()
        );

        verify(books).findWithPublisherByIdIn(List.of(2L, 1L));
        assertTrue(service.calculateOptimalStocks(List.of()).isEmpty());
    }

    @Test
    void simpleSuggestionsKeepOnlyReorderAndUnderstockInInputOrder() {
        var highStock = new Book("9781234567890", "Overstock");
        highStock.setId(1L);
        var lowStock = new Book("9781234567891", "Understock");
        lowStock.setId(2L);
        lowStock.setSellingPrice(new BigDecimal("50"));
        var noStock = new Book("9781234567892", "Reorder");
        noStock.setId(3L);
        var ids = List.of(1L, 2L, 3L);
        when(books.findWithPublisherByIdIn(ids)).thenReturn(List.of(highStock, lowStock, noStock));
        var excess = new Inventory(highStock);
        excess.setStoreStock(500);
        var shortage = new Inventory(lowStock);
        shortage.setStoreStock(15);
        when(inventories.findByBookIdIn(anyCollection())).thenReturn(List.of(excess, shortage));
        var demand = demand(2L, 120L);
        when(orders.sumQuantityByBookIdsAndOrderDateBetween(anyCollection(), any(), any()))
            .thenReturn(List.of(demand));

        assertEquals(
            List.of("UNDERSTOCK", "REORDER_NEEDED"),
            service.getOrderSuggestions(ids).stream().map(OptimalStockDto::getStockStatus).toList()
        );

        assertTrue(service.getOrderSuggestions(List.of()).isEmpty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-10"})
    void invalidPricesUseMinimumEoq(String price) {
        book(price);
        stubDemand();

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
        book("50");
        stubDemand();

        var result = service.calculateOptimalStock(1L);

        assertEquals(31, result.getEconomicOrderQuantity());
        assertEquals(4, result.getSafetyStock());
        assertEquals(9, result.getReorderPoint());
        LocalDate today = LocalDate.now();
        verify(orders).sumQuantityByBookIdsAndOrderDateBetween(
            List.of(1L), today.minusMonths(12).atStartOfDay(), today.atStartOfDay());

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

    private void stubDemand() {
        var demand = demand(1L, 120L);
        when(orders.sumQuantityByBookIdsAndOrderDateBetween(anyCollection(), any(), any()))
            .thenReturn(List.of(demand));
    }

    private OrderRepository.BookDemand demand(long bookId, long quantity) {
        var row = mock(OrderRepository.BookDemand.class);
        when(row.getBookId()).thenReturn(bookId);
        when(row.getQuantity()).thenReturn(quantity);
        return row;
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
