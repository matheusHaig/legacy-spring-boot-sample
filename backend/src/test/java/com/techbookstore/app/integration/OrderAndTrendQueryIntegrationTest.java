package com.techbookstore.app.integration;

import com.techbookstore.app.config.DataInitializer;
import com.techbookstore.app.dto.OrderDto;
import com.techbookstore.app.dto.TechCategoryAnalysisDto;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.exception.BookNotFoundException;
import com.techbookstore.app.mapper.OrderMapper;
import com.techbookstore.app.repository.*;
import com.techbookstore.app.service.OrderResponseService;
import com.techbookstore.app.service.TechTrendAnalysisService;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.orm.jpa.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
    "spring.jpa.open-in-view=false",
    "spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true",
    "spring.cache.type=simple",
    "spring.datasource.url=jdbc:h2:mem:order-trend-query-count;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
class OrderAndTrendQueryIntegrationTest {
    @MockBean private DataInitializer initializer;
    @Autowired private TransactionTemplate transactions;
    @Autowired private BookRepository books;
    @Autowired private PublisherRepository publishers;
    @Autowired private OrderRepository orders;
    @Autowired private TechCategoryRepository categories;
    @Autowired private TechTrendAnalysisRepository trends;
    @Autowired private TechRelationshipRepository relationships;
    @Autowired private OrderResponseService orderService;
    @Autowired private TechTrendAnalysisService trendService;
    @Autowired private SelectCounter selects;

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 50})
    void measuresPagedOrdersWithItems(int size) {
        var start = LocalDateTime.of(2026, 1, 1, 0, 0);
        String prefix = "PAGE-" + size + "-";
        transactions.executeWithoutResult(status -> {
            for (int index = 0; index <= size; index++) {
                Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
                order.setOrderNumber(prefix + index);
                order.setCustomerId((long) size);
                order.setOrderDate(start.plusDays(index));
                if (index != 1 || size == 1) {
                    Book book = books.save(book(size, index));
                    order.getOrderItems().add(new OrderItem(order, book, 2, BigDecimal.TEN));
                    order.getOrderItems().add(new OrderItem(order, book, 3, BigDecimal.TEN));
                }
                orders.save(order);
            }
        });

        var pageable = PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "orderDate"));
        selects.begin();
        var page = orderService.getOrdersWithFilters(Order.OrderStatus.PENDING, Order.OrderType.ONLINE,
            (long) size, start, start.plusDays(size), pageable);
        int filterCount = selects.end();
        selects.begin();
        var search = orderService.searchOrders(prefix, pageable);
        int searchCount = selects.end();

        List<String> expected = IntStream.iterate(size, index -> index - 1).limit(size)
            .mapToObj(index -> prefix + index).toList();
        assertThat(page.getTotalElements()).isEqualTo(size + 1);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent()).extracting(OrderDto::getOrderNumber).containsExactlyElementsOf(expected);
        assertThat(search.getContent()).usingRecursiveComparison().isEqualTo(page.getContent());
        assertThat(search.getTotalElements()).isEqualTo(page.getTotalElements());
        assertThat(page.getContent().getFirst().getOrderItems())
            .allSatisfy(item -> assertThat(item.getBookTitle()).isEqualTo("Book " + size));
        if (size > 1) {
            assertThat(page.getContent().getLast().getOrderItems()).isEmpty();
        }
        var secondPage = orderService.searchOrders(prefix, pageable.next());
        assertThat(secondPage.getContent()).extracting(OrderDto::getOrderNumber).containsExactly(prefix + "0");
        assertThat(secondPage.getTotalElements()).isEqualTo(size + 1);
        assertThat(orderService.searchOrders(prefix, pageable.withPage(2)).getContent()).isEmpty();
        assertThat(filterCount).isEqualTo(3);
        assertThat(searchCount).isEqualTo(3);
        System.out.printf("T22 queries order page size=%d filters=%d search=%d%n", size, filterCount, searchCount);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 10, 50, 501})
    void measuresCustomerOrdersWithItems(int size) {
        long customerId = 10_000L + size;
        transactions.executeWithoutResult(status -> {
            for (int index = 0; index < size; index++) {
                Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
                order.setOrderNumber("CUSTOMER-" + size + "-" + index);
                order.setCustomerId(customerId);
                order.setOrderDate(LocalDateTime.of(2026, 2, 1, 0, 0).minusDays(index));
                if (index != 1) {
                    Book book = books.save(book(1_000 + size, index));
                    order.getOrderItems().add(new OrderItem(order, book, 2, BigDecimal.TEN));
                    order.getOrderItems().add(new OrderItem(order, book, 3, BigDecimal.TEN));
                }
                orders.save(order);
            }
        });

        // Reproduce the previous lookup and DTO mapping in a fresh persistence context.
        selects.begin();
        var baseline = transactions.execute(status -> orders.findByCustomerId(customerId).stream()
            .map(OrderMapper::toDto).toList());
        int before = selects.end();

        selects.begin();
        var result = orderService.getOrdersByCustomerId(customerId);
        int after = selects.end();

        assertThat(result).hasSize(size).usingRecursiveComparison().isEqualTo(baseline);
        assertThat(after).isEqualTo(1 + (size + 499) / 500);
        System.out.printf("T22 queries customer orders=%d before=%d after=%d%n", size, before, after);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 50})
    void measuresBookLookupsForOrderCreation(int size) {
        List<Book> savedBooks = transactions.execute(status -> IntStream.range(0, size)
            .mapToObj(index -> books.save(book(100 + size, index))).toList());
        Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
        List<Long> expectedIds = new ArrayList<>();
        for (int index = size - 1; index >= 0; index--) {
            var reference = new Book();
            reference.setId(savedBooks.get(index).getId());
            order.getOrderItems().add(new OrderItem(order, reference, index + 1, BigDecimal.ZERO));
            expectedIds.add(reference.getId());
        }
        order.getOrderItems().add(new OrderItem(order, order.getOrderItems().getFirst().getBook(), 2, BigDecimal.ZERO));
        expectedIds.add(expectedIds.getFirst());

        selects.begin();
        var created = orderService.createOrder(order);
        int count = selects.end();
        assertThat(created.getOrderItems()).extracting(item -> item.getBookId()).containsExactlyElementsOf(expectedIds);
        assertThat(created.getTotalAmount()).isEqualByComparingTo(
            BigDecimal.TEN.multiply(BigDecimal.valueOf((long) size * (size + 1) / 2 + 2)));
        assertThat(count).isEqualTo(1);
        System.out.printf("T22 queries order creation distinct books=%d selects=%d%n", size, count);
    }

    @Test
    void reportsTheFirstInvalidBookInItemOrderAndDoesNotSaveTheOrder() {
        Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
        for (Long id : List.of(Long.MAX_VALUE, Long.MAX_VALUE - 1)) {
            Book reference = new Book();
            reference.setId(id);
            order.getOrderItems().add(new OrderItem(order, reference, 1, BigDecimal.ZERO));
        }

        assertThatThrownBy(() -> orderService.createOrder(order))
            .isInstanceOf(BookNotFoundException.class)
            .hasMessage("Book not found with ID: " + Long.MAX_VALUE);
        assertThat(orders.findByOrderNumber(order.getOrderNumber())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 50})
    void measuresTrendReportAtDifferentCatalogSizes(int size) {
        var date = LocalDate.now();
        transactions.executeWithoutResult(status -> {
            relationships.deleteAllInBatch();
            trends.deleteAllInBatch();
            categories.deleteAllInBatch();
            TechCategory competitor = category("COMPETITOR", null, size);
            for (int index = 0; index < size; index++) {
                TechCategory root = category("ROOT-" + index, null, index);
                TechCategory child = category("CHILD-" + index, root, 0);
                trend(root, date.minusMonths(1), 1);
                trend(root, date, 10);
                trend(child, date, 20);
                relationships.save(new TechRelationship(root, competitor, TechRelationship.RelationshipType.COMPETITIVE,
                    new BigDecimal("-0.50")));
                relationships.save(new TechRelationship(competitor, child, TechRelationship.RelationshipType.COMPLEMENTARY,
                    new BigDecimal("0.40")));
            }
        });

        selects.begin();
        var report = trendService.generateTechTrendReport();
        int reportCount = selects.end();
        selects.begin();
        var detail = trendService.analyzeTechCategoryTrends("ROOT-0");
        int detailCount = selects.end();

        assertThat(report.categoryAnalysis).extracting(TechCategoryAnalysisDto::getCategoryCode)
            .containsExactlyElementsOf(IntStream.rangeClosed(0, size)
                .mapToObj(index -> index == size ? "COMPETITOR" : "ROOT-" + index).toList());
        assertThat(report.marketOverview.totalCategories).isEqualTo(2 * size);
        assertThat(report.marketOverview.totalMarketRevenue).isEqualByComparingTo(BigDecimal.valueOf(30L * size));
        assertThat(report.technologyCorrelations.totalRelationships).isEqualTo(2 * size);
        assertThat(detail).usingRecursiveComparison().isEqualTo(report.categoryAnalysis.getFirst());
        assertThat(detail.getMetrics().getTotalRevenue()).isEqualByComparingTo("10");
        assertThat(detail.getSubCategories()).singleElement().satisfies(child -> {
            assertThat(child.getSubCategoryCode()).isEqualTo("CHILD-0");
            assertThat(child.getRevenue()).isEqualByComparingTo("20");
        });
        assertThat(detail.getCompetitiveTechnologies()).singleElement()
            .satisfies(related -> assertThat(related.getCompetitorCategory()).isEqualTo("COMPETITOR"));
        assertThat(reportCount).isEqualTo(6);
        assertThat(detailCount).isEqualTo(4);
        System.out.printf("T22 queries trend report roots=%d report=%d detail=%d%n", size + 1, reportCount, detailCount);
    }

    @Test
    void retainsSameDateRowsInMarketTotalsAndReportRecommendations() {
        var date = LocalDate.now();
        transactions.executeWithoutResult(status -> {
            relationships.deleteAllInBatch();
            trends.deleteAllInBatch();
            categories.deleteAllInBatch();
            TechCategory root = category("TIE-ROOT", null, 0);
            TechCategory child = category("TIE-CHILD", root, 0);
            TechCategory leaf = category("TIE-LEAF", child, 0);
            for (TechTrendAnalysis analysis : List.of(trend(root, date, 5), trend(root, date, 7), trend(leaf, date, 9))) {
                analysis.setLifecycleStage(TechTrendAnalysis.LifecycleStage.EMERGING);
                analysis.setInvestmentRecommendation("Invest");
            }
            relationships.save(new TechRelationship(root, leaf, TechRelationship.RelationshipType.COMPETITIVE,
                new BigDecimal("0.50")));
        });

        selects.begin();
        var report = trendService.generateTechTrendReport();
        assertThat(selects.end()).isEqualTo(6);
        assertThat(report.marketOverview.totalCategories).isEqualTo(3);
        assertThat(report.marketOverview.totalMarketRevenue).isEqualByComparingTo("21");
        assertThat(report.investmentRecommendations).extracting(item -> item.categoryCode)
            .containsExactlyInAnyOrder("TIE-ROOT", "TIE-ROOT", "TIE-LEAF");
        assertThat(report.emergingTechnologies).extracting(item -> item.categoryCode)
            .containsExactlyInAnyOrder("TIE-ROOT", "TIE-ROOT", "TIE-LEAF");
        assertThat(report.categoryAnalysis).singleElement().satisfies(category -> {
            assertThat(category.getMetrics().getTotalRevenue()).isEqualByComparingTo("5");
            assertThat(category.getCompetitiveTechnologies()).singleElement()
                .satisfies(related -> assertThat(related.getCompetitorCategory()).isEqualTo("TIE-LEAF"));
        });
        assertThat(trendService.analyzeTechCategoryTrends("TIE-ROOT").getMetrics().getTotalRevenue())
            .isEqualByComparingTo("5");
    }

    private Book book(int group, int index) {
        Book book = new Book(String.format("978%04d%06d", group, index), "Book " + index);
        book.setSellingPrice(BigDecimal.TEN);
        book.setPublisher(publishers.save(new Publisher("Publisher " + group + "-" + index)));
        return book;
    }

    private TechCategory category(String code, TechCategory parent, int displayOrder) {
        TechCategory category = new TechCategory(code, code);
        category.setParent(parent);
        category.setDisplayOrder(displayOrder);
        return categories.save(category);
    }

    private TechTrendAnalysis trend(TechCategory category, LocalDate date, int revenue) {
        TechTrendAnalysis trend = new TechTrendAnalysis(category, date);
        trend.setTotalRevenue(BigDecimal.valueOf(revenue));
        return trends.save(trend);
    }

    @TestConfiguration
    static class CountQueries {
        @Bean
        SelectCounter selectCounter() {
            return new SelectCounter();
        }
    }

    static class SelectCounter implements StatementInspector, HibernatePropertiesCustomizer {
        private final ThreadLocal<Integer> count = new ThreadLocal<>();

        @Override
        public void customize(java.util.Map<String, Object> properties) {
            properties.put("hibernate.session_factory.statement_inspector", this);
        }

        @Override
        public String inspect(String sql) {
            Integer current = count.get();
            if (current != null && sql.stripLeading().toLowerCase(Locale.ROOT).startsWith("select")) {
                count.set(current + 1);
            }
            return sql;
        }

        void begin() {
            count.set(0);
        }

        int end() {
            int result = count.get();
            count.remove();
            return result;
        }
    }
}
