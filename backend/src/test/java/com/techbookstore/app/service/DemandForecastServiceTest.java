package com.techbookstore.app.service;

import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DemandForecastServiceTest {
    private final DemandForecastRepository forecasts = mock(DemandForecastRepository.class);
    private final BookRepository books = mock(BookRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final DemandForecastService service = new DemandForecastService(forecasts, books, orders);
    private final LocalDate date = LocalDate.of(2026, 5, 1);

    @Test
    void noHistoryProducesMinimumForecastForEveryAlgorithm() {
        prepareBook();
        var result = assertDoesNotThrow(() -> service.generateForecast(1L, date, 1));
        assertEquals(Set.of("MOVING_AVERAGE", "EXPONENTIAL_SMOOTHING", "LINEAR_REGRESSION",
            "SEASONAL_ADJUSTED", "ENSEMBLE"), result.stream().map(DemandForecast::getAlgorithm).collect(java.util.stream.Collectors.toSet()));
        assertEquals(5, result.size());
        result.forEach(f -> {
            assertEquals(1, f.getPredictedDemand());
            assertEquals(date, f.getForecastDate());
        });
        verify(forecasts).saveAll(result);
    }

    @Test
    void movingAverageUsesMatchingOrderItemsAndSeasonalForecastUsesForecastMonth() {
        var book = prepareBook();
        var otherBook = new Book();
        otherBook.setId(2L);
        var forecastDate = LocalDate.of(2026, 9, 1);
        var order = new Order();
        order.setOrderDate(forecastDate.minusMonths(1).atStartOfDay());
        order.getOrderItems().add(new OrderItem(order, book, 2, BigDecimal.TEN));
        order.getOrderItems().add(new OrderItem(order, book, 5, BigDecimal.TEN));
        order.getOrderItems().add(new OrderItem(order, otherBook, 100, BigDecimal.TEN));
        when(orders.findByOrderDateBetween(any(), any())).thenReturn(List.of(order));

        var predictions = service.generateForecast(1L, forecastDate, 1);

        assertEquals(4, predictions.stream().filter(f -> f.getAlgorithm().equals("MOVING_AVERAGE"))
            .findFirst().orElseThrow().getPredictedDemand());
        assertEquals(6, predictions.stream().filter(f -> f.getAlgorithm().equals("SEASONAL_ADJUSTED"))
            .findFirst().orElseThrow().getPredictedDemand());
        verify(orders, times(2)).findByOrderDateBetween(
            forecastDate.minusMonths(6).atStartOfDay(), forecastDate.atStartOfDay());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void insufficientMonthsUseLinearRegressionFallback(int months) {
        var book = prepareBook();
        var history = new ArrayList<Order>();
        for (int i = 1; i <= months; i++) {
            var order = new Order();
            order.setOrderDate(date.minusMonths(i).atStartOfDay());
            order.getOrderItems().add(new OrderItem(order, book, 10, BigDecimal.TEN));
            history.add(order);
        }
        when(orders.findByOrderDateBetween(any(), any())).thenReturn(history);
        var linear = service.generateForecast(1L, date, 1).stream()
            .filter(f -> f.getAlgorithm().equals("LINEAR_REGRESSION")).findFirst().orElseThrow();
        assertEquals(1, linear.getPredictedDemand());
        assertEquals(0.50, linear.getConfidence().doubleValue());
    }

    @Test
    void noForecastsReturnDefaultAccuracy() {
        var accuracy = assertDoesNotThrow(() -> service.evaluateAccuracy("ENSEMBLE", date, date.plusMonths(1)));
        assertEquals(0, accuracy.getMae().signum());
        assertEquals(0, accuracy.getRmse().signum());
        assertEquals(0, accuracy.getMape().compareTo(BigDecimal.valueOf(100)));
        verifyNoInteractions(orders);
    }

    @Test
    void zeroActualDemandDoesNotDivideByZero() {
        var book = new Book();
        book.setId(1L);
        when(forecasts.findByAlgorithmAndForecastDate("ENSEMBLE", date))
            .thenReturn(List.of(new DemandForecast(book, date, 10, "ENSEMBLE", 0.85)));
        var accuracy = assertDoesNotThrow(() -> service.evaluateAccuracy("ENSEMBLE", date, date.plusMonths(1)));
        assertEquals(new BigDecimal("10.00"), accuracy.getMae());
        assertEquals(new BigDecimal("0.00"), accuracy.getMape());
        assertEquals(new BigDecimal("10.00"), accuracy.getRmse());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void generateRejectsEachRequiredNull(int parameter) {
        assertThrows(IllegalArgumentException.class,
            () -> service.generateForecast(parameter == 0 ? null : 1L, parameter == 1 ? null : date, 1));
        verifyNoInteractions(books, forecasts, orders);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void accuracyRejectsEachRequiredNull(int parameter) {
        assertThrows(IllegalArgumentException.class, () -> service.evaluateAccuracy(
            parameter == 0 ? null : "ENSEMBLE", parameter == 1 ? null : date, parameter == 2 ? null : date));
        verifyNoInteractions(books, forecasts, orders);
    }

    @Test
    void ensembleRejectsNullHorizon() {
        assertThrows(IllegalArgumentException.class, () -> service.generateEnsembleForecasts(null));
        verifyNoInteractions(books, forecasts, orders);
    }

    @Test
    void ensembleWithoutHistoryKeepsMinimumDemandAndFiniteBounds() {
        var book = new Book();
        book.setId(1L);
        when(books.findAll()).thenReturn(List.of(book));
        var result = assertDoesNotThrow(() -> service.generateEnsembleForecasts(30));
        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getForecastedDemand());
        assertEquals(new BigDecimal("1.2"), result.get(0).getUpperBound());
        assertEquals(new BigDecimal("0.8"), result.get(0).getLowerBound());
    }
    private Book prepareBook() {
        var book = new Book();
        book.setId(1L);
        when(books.findById(1L)).thenReturn(Optional.of(book));
        when(forecasts.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        return book;
    }
}
