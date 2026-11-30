package com.techbookstore.app.integration;

import com.techbookstore.app.config.DataInitializer;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = {"spring.sql.init.mode=never", "spring.datasource.url=jdbc:h2:mem:initializer-regression;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
@Import(DataInitializer.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DataInitializerIntegrationTest {
    @Autowired private DataInitializer initializer;
    @Autowired private BookRepository books;
    @Autowired private PublisherRepository publishers;
    @Autowired private AuthorRepository authors;
    @Autowired private InventoryRepository inventory;
    @SpyBean private OrderRepository orders;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private EntityManager entityManager;

    @BeforeEach
    void clearDatabase() {
        reset(orders);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            orders.deleteAll();
            inventory.deleteAll();
            books.deleteAll();
            authors.deleteAll();
            publishers.deleteAll();
        });
    }

    @Test
    void emptyDatabaseReceivesCompleteSampleData() throws Exception {
        assertTrue(AopUtils.isAopProxy(initializer));
        initializer.run();
        assertCounts(3, 2, 2, 3, 3);
        initializer.run();
        assertCounts(3, 2, 2, 3, 3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"book", "publisher"})
    void eitherExistingBooksOrPublishersPreventsInitialization(String existing) throws Exception {
        if (existing.equals("book")) {
            books.saveAndFlush(new Book("9781234567890", "Existing"));
        } else {
            publishers.saveAndFlush(new Publisher("Existing"));
        }
        initializer.run();
        assertCounts(existing.equals("book") ? 1 : 0, existing.equals("publisher") ? 1 : 0, 0, 0, 0);
    }

    @Test
    void failureAfterRealInsertsRollsBackEveryTable() {
        assertTrue(AopUtils.isAopProxy(initializer));
        doAnswer(invocation -> {
            entityManager.flush();
            // These queries execute inside run's transaction, after real inserts reached H2.
            assertCounts(3, 2, 2, 3, 1);
            throw new IllegalStateException("Simulated second order failure");
        }).when(orders).save(argThat(order -> order != null
            && "ORD-20250125-0002".equals(order.getOrderNumber())));

        var failure = assertThrows(IllegalStateException.class, () -> initializer.run());
        assertEquals("Simulated second order failure", failure.getMessage());
        // No test transaction surrounds run: these queries observe the completed rollback.
        assertCounts(0, 0, 0, 0, 0);
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
            assertEquals(0L, entityManager.createQuery("select count(i) from OrderItem i", Long.class).getSingleResult()));
    }

    private void assertCounts(long bookCount, long publisherCount, long authorCount, long inventoryCount, long orderCount) {
        assertAll(
            () -> assertEquals(bookCount, books.count()),
            () -> assertEquals(publisherCount, publishers.count()),
            () -> assertEquals(authorCount, authors.count()),
            () -> assertEquals(inventoryCount, inventory.count()),
            () -> assertEquals(orderCount, orders.count()));
    }
}
