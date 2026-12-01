package com.techbookstore.app.service;

import com.techbookstore.app.entity.*;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false, properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ActiveProfiles("test")
@Import({InventoryAnalyticsService.class, DeadStockAnalysisService.class, InventoryRiskAnalysisService.class,
    OptimalStockCalculatorService.class, DemandForecastService.class,
    ABCXYZAnalysisService.class, TechObsolescenceAnalysisService.class, SeasonalAnalysisService.class})
class InventoryServiceQueryIntegrationTest {
    @Autowired private TestEntityManager entities;
    @Autowired private InventoryAnalyticsService analytics;
    @Autowired private OptimalStockCalculatorService stock;
    @Autowired private DemandForecastService demand;
    @Autowired private ABCXYZAnalysisService abcxyz;
    @Autowired private TechObsolescenceAnalysisService obsolescence;

    @ParameterizedTest
    @ValueSource(ints = {3, 16})
    void analyticsAndPlanningQueries(int size) {
        LocalDate today = LocalDate.now();
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Book book = entities.persist(new Book(String.format("978%010d", i), "Java " + i));
            book.setSellingPrice(BigDecimal.valueOf(50));
            book.setPublicationDate(today.minusYears(2));
            book.setPublisher(entities.persist(new Publisher("Publisher " + i)));
            ids.add(book.getId());

            if (i != 0) {
                Inventory inventory = new Inventory(book);
                inventory.setStoreStock(3);
                inventory.setLastSoldDate(i == 1 ? today.minusDays(90) : null);
                entities.persist(inventory);
                entities.persist(new OptimalStockSettings(book, 10, 3, 2, 8));
            }

            entities.persist(new ABCXYZAnalysis(book, "A", "X", BigDecimal.valueOf(i), BigDecimal.ONE, today));
            entities.persist(new ObsolescenceAssessment(book, "HIGH", 12, BigDecimal.valueOf(i), today));
            entities.persist(new DemandForecast(book, today, 20, "ENSEMBLE", 0.85));
            addOrder(i + "-a", book, today.minusMonths(1).atStartOfDay(), 9, 6);
            addOrder(i + "-b", book, today.minusMonths(4).atStartOfDay(), 28);
            addOrder(i + "-c", book, today.minusMonths(2).atStartOfDay(), 12);
            addOrder(i + "-d", book, today.atStartOfDay(), 8);
            addOrder(i + "-e", book, today.atTime(12, 0), 10);
        }

        Statistics statistics = entities.getEntityManager().getEntityManagerFactory()
            .unwrap(SessionFactory.class).getStatistics();
        var report = measure(statistics, "inventory", 5, 0, () -> analytics.generateInventoryAnalysis(null, null));
        assertThat(report.getTurnoverAnalysis()).hasSize(size - 1);
        assertThat(report.getDeadStockAnalysis()).hasSize(size - 2);
        var categories = measure(statistics, "abcxyz", 1, 0, () -> abcxyz.getAnalysisByCategory(today));
        assertThat(categories).hasSize(9);
        assertThat(categories.get("AX")).hasSize(size);
        var risks = measure(statistics, "risks", 1, 0, () -> obsolescence.getAnalysisByRiskLevel(today));
        assertThat(risks).hasSize(3);
        assertThat(risks.get("HIGH")).hasSize(size)
            .extracting(ObsolescenceAssessment::getRiskScore).isSortedAccordingTo(Comparator.reverseOrder());

        var stocks = measure(statistics, "bulk stock", 3, 0, () -> stock.calculateOptimalStocks(ids));
        assertThat(stocks).extracting(item -> item.getBookId()).containsExactlyElementsOf(ids);
        assertThat(stocks).extracting(item -> item.getEconomicOrderQuantity()).containsOnly(22);
        var levels = measure(statistics, "stock levels", 3, 0, stock::calculateOptimalLevels);
        assertThat(levels).hasSize(size);
        var reorder = measure(statistics, "reorder", 1, 0, stock::getBooksNeedingReorder);
        assertThat(reorder).hasSize(size - 1);
        assertThat(reorder).extracting(item -> item.getCurrentStock()).containsOnly(3);

        var ensemble = measure(statistics, "ensemble", 2, 0, () -> demand.generateEnsembleForecasts(30));
        assertThat(ensemble).extracting(item -> item.getForecastedDemand()).containsOnly(15);
        var accuracy = measure(statistics, "accuracy", 2, 0,
            () -> demand.evaluateAccuracy("ENSEMBLE", today, today.plusMonths(1)));
        assertThat(accuracy.getMae()).isEqualByComparingTo("2.00");
        assertThat(accuracy.getMape()).isEqualByComparingTo("11.11");
        assertThat(accuracy.getRmse()).isEqualByComparingTo("2.00");
        var forecast = measure(statistics, "forecast", 4, 5, () -> demand.generateForecast(ids.getFirst(), today, 2));
        assertThat(forecast).extracting(DemandForecast::getPredictedDemand)
            .containsExactlyElementsOf(expectedForecast(today));
        assertThat(forecast).allSatisfy(item -> assertThat(item.getId()).isNotNull());

        var calculatedCategories = measure(statistics, "write ABC/XYZ", 1, size,
            () -> abcxyz.performAnalysis(today.minusDays(1)));
        assertThat(calculatedCategories).hasSize(size).allSatisfy(item -> assertThat(item.getId()).isNotNull());
        var calculatedRisks = measure(statistics, "write risks", 1, size,
            () -> obsolescence.performObsolescenceAnalysis(today.minusDays(1)));
        assertThat(calculatedRisks).hasSize(size).allSatisfy(item -> assertThat(item.getId()).isNotNull());
    }

    private <T> T measure(Statistics statistics, String scenario, int selects, int inserts, Supplier<T> operation) {
        entities.flush();
        entities.clear();
        statistics.clear();
        T result = operation.get();
        entities.flush();
        System.out.printf("T-22 %s = %d SQL, %d inserts%n", scenario,
            statistics.getPrepareStatementCount(), statistics.getEntityInsertCount());
        assertThat(statistics.getPrepareStatementCount()).as(scenario + " SQL").isEqualTo(selects + inserts);
        assertThat(statistics.getEntityInsertCount()).as(scenario + " inserts").isEqualTo(inserts);
        return result;
    }

    private List<Integer> expectedForecast(LocalDate date) {
        // Original encounter order is deliberately out of chronological order.
        var monthlyDemand = List.of(
            Map.entry(date.minusMonths(1), 9),
            Map.entry(date.minusMonths(1), 6),
            Map.entry(date.minusMonths(4), 28),
            Map.entry(date.minusMonths(2), 12),
            Map.entry(date, 8)
        ).stream().collect(Collectors.groupingBy(item -> item.getKey().withDayOfMonth(1),
            Collectors.summingInt(Map.Entry::getValue)));
        double smoothed = 63.0 / 4;
        for (int quantity : monthlyDemand.values()) {
            smoothed = 0.3 * quantity + 0.7 * smoothed;
        }
        int movingAverage = 25;
        int exponentialSmoothing = (int) Math.round(smoothed * 2);
        int linearRegression = 1;
        int seasonal = BigDecimal.valueOf(movingAverage)
            .multiply(SeasonalAnalysisService.forecastMultiplier(date.getMonth()))
            .setScale(0, RoundingMode.HALF_UP).intValue();
        int ensemble = (int) Math.round(movingAverage * 0.25 + exponentialSmoothing * 0.30
            + linearRegression * 0.25 + seasonal * 0.20);
        return List.of(movingAverage, exponentialSmoothing, linearRegression, seasonal, ensemble);
    }

    private void addOrder(String number, Book book, LocalDateTime date, int... quantities) {
        Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
        order.setOrderNumber(number);
        order.setOrderDate(date);
        for (int quantity : quantities) {
            order.getOrderItems().add(new OrderItem(order, book, quantity, BigDecimal.TEN));
        }
        entities.persist(order);
    }
}
