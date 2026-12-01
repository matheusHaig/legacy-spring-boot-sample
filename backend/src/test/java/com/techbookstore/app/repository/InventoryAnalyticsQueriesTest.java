package com.techbookstore.app.repository;

import com.techbookstore.app.entity.*;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class InventoryAnalyticsQueriesTest {
    @Autowired private TestEntityManager entities;
    @Autowired private OrderRepository orders;
    @Autowired private InventoryRepository inventories;
    @Autowired private ABCXYZAnalysisRepository abcxyz;
    @Autowired private ObsolescenceAssessmentRepository obsolescence;

    @Test
    void aggregatesOrderItemsByBookAndCalendarMonthWithInclusiveBoundaries() {
        Book first = book("9780000000001");
        Book second = book("9780000000002");
        Book noSales = book("9780000000003");
        var start = LocalDateTime.of(2025, 12, 31, 12, 0);
        var end = LocalDateTime.of(2026, 2, 1, 12, 0);

        order("BEFORE", start.minusSeconds(1), Order.OrderStatus.DELIVERED, first, 100);
        order("FIRST", start, Order.OrderStatus.PENDING, first, 2, 4);
        order("SECOND", start, Order.OrderStatus.DELIVERED, second, 5);
        order("LAST", end, Order.OrderStatus.CANCELLED, first, 9);
        order("AFTER", end.plusSeconds(1), Order.OrderStatus.DELIVERED, first, 100);
        entities.flush();
        entities.clear();

        List<Long> ids = List.of(first.getId(), second.getId(), noSales.getId());
        assertThat(orders.sumQuantityByBookIdsAndOrderDateBetween(ids, start, end))
            .extracting(OrderRepository.BookDemand::getBookId, OrderRepository.BookDemand::getQuantity)
            .containsExactlyInAnyOrder(tuple(first.getId(), 15L), tuple(second.getId(), 5L));
        assertThat(orders.averageItemQuantityByBookIdAndOrderDateBetween(first.getId(), start, end)).contains(5.0);
        assertThat(orders.averageItemQuantityByBookIdAndOrderDateBetween(noSales.getId(), start, end)).isEmpty();
        assertThat(orders.sumMonthlyQuantityByBookIdsAndOrderDateBetween(ids, start, end))
            .extracting(OrderRepository.MonthlyBookDemand::getBookId, OrderRepository.MonthlyBookDemand::getYear,
                OrderRepository.MonthlyBookDemand::getMonth, OrderRepository.MonthlyBookDemand::getQuantity)
            .containsExactly(tuple(first.getId(), 2025, 12, 6L), tuple(first.getId(), 2026, 2, 9L),
                tuple(second.getId(), 2025, 12, 5L));
    }

    @Test
    void limitsInventoryAndClassificationsToRequestedBooksDatesAndGroups() {
        Book first = book("9780000000001");
        Book second = book("9780000000002");
        Book third = book("9780000000003");
        Book noInventory = book("9780000000004");
        entities.persist(new Inventory(first));
        entities.persist(new Inventory(second));
        entities.persist(new Inventory(third));
        var date = LocalDate.of(2026, 1, 1);
        classification(first, "A", "X", 10, date);
        classification(second, "B", "Y", 20, date);
        classification(third, "C", "Z", 30, date);
        classification(first, "A", "X", 99, date.minusDays(1));
        assessment(first, "HIGH", 30, date);
        assessment(second, "MEDIUM", 20, date);
        assessment(third, "LOW", 10, date);
        assessment(first, "HIGH", 99, date.minusDays(1));
        entities.flush();
        entities.clear();

        var inventory = inventories.findByBookIdIn(List.of(first.getId(), third.getId(), noInventory.getId()));
        entities.clear();
        var turnover = abcxyz.findWithBookByAnalysisDateOrderBySalesContributionDesc(date);
        entities.clear();
        var grouped = abcxyz.findByAnalysisDateAndAbcCategoryInAndXyzCategoryIn(date, List.of("A", "B"), List.of("X"));
        entities.clear();
        var risks = obsolescence.findByAssessmentDateAndRiskLevelInOrderByRiskScoreDesc(date, List.of("MEDIUM", "HIGH"));
        entities.clear();

        assertThat(inventory).extracting(item -> loadedBookId(item.getBook()))
            .containsExactlyInAnyOrder(first.getId(), third.getId());
        assertThat(turnover).extracting(item -> loadedBookId(item.getBook()))
            .containsExactly(third.getId(), second.getId(), first.getId());
        assertThat(grouped).extracting(item -> loadedBookId(item.getBook())).containsExactly(first.getId());
        assertThat(risks).extracting(item -> loadedBookId(item.getBook()), ObsolescenceAssessment::getRiskLevel)
            .containsExactly(tuple(first.getId(), "HIGH"), tuple(second.getId(), "MEDIUM"));
    }

    private Long loadedBookId(Book book) {
        assertThat(Hibernate.isInitialized(book)).isTrue();
        assertThat(Hibernate.isInitialized(book.getPublisher())).isTrue();
        assertThat(book.getTitle()).startsWith("Book");
        return book.getId();
    }

    private Book book(String isbn) {
        Book book = new Book(isbn, "Book " + isbn);
        book.setPublisher(entities.persist(new Publisher("Publisher " + isbn)));
        return entities.persist(book);
    }

    private void order(String number, LocalDateTime date, Order.OrderStatus status, Book book, int... quantities) {
        Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
        order.setOrderNumber(number);
        order.setOrderDate(date);
        order.setStatus(status);
        for (int quantity : quantities) {
            order.getOrderItems().add(new OrderItem(order, book, quantity, BigDecimal.TEN));
        }
        entities.persist(order);
    }

    private void classification(Book book, String abc, String xyz, int sales, LocalDate date) {
        entities.persist(new ABCXYZAnalysis(book, abc, xyz, BigDecimal.valueOf(sales), BigDecimal.ONE, date));
    }

    private void assessment(Book book, String level, int score, LocalDate date) {
        entities.persist(new ObsolescenceAssessment(book, level, 12, BigDecimal.valueOf(score), date));
    }
}
