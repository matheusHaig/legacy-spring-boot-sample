package com.techbookstore.app.integration;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import com.techbookstore.app.service.BookService;
import com.techbookstore.app.service.AdvancedInventoryService;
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
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties = "spring.sql.init.mode=never")
@ActiveProfiles("test")
@Import({BookService.class, AdvancedInventoryService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class LayeredServicesIntegrationTest {
    @Autowired private BookService bookService;
    @Autowired private AdvancedInventoryService inventoryService;
    @SpyBean private BookRepository books;
    @SpyBean private InventoryRepository inventories;
    @Autowired private PublisherRepository publishers;
    @Autowired private InventoryTransactionRepository movements;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private EntityManager entityManager;
    private Long bookId;
    private Long inventoryId;

    @BeforeEach
    void fixture() {
        reset(books, inventories);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var publisher = publishers.save(new Publisher("Publisher " + UUID.randomUUID()));
            var book = new Book(UUID.randomUUID().toString().substring(0,13), "Original");
            book.setPublisher(publisher);
            books.saveAndFlush(book);
            bookId = book.getId();
            var inventory = new Inventory(book);
            inventory.setStoreStock(10);
            inventory.setWarehouseStock(5);
            inventories.saveAndFlush(inventory);
            inventoryId = inventory.getId();
        });
    }

    @Test
    void bookUpdateRollsBackChangesAlreadyFlushedToDatabase() {
        assertTrue(AopUtils.isAopProxy(bookService));
        doAnswer(inv -> {
            assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            entityManager.flush();
            assertEquals("Changed", entityManager.createQuery("select b.title from Book b where b.id = :id", String.class)
                .setParameter("id",bookId).getSingleResult());
            throw new IllegalStateException("Simulated write failure");
        }).when(books).save(any(Book.class));
        var request = new UpdateBookRequest();
        request.setIsbn13("9781234567890");
        request.setTitle("Changed");
        assertThrows(IllegalStateException.class, () -> bookService.updateBook(bookId,request));
        assertEquals("Original", books.findById(bookId).orElseThrow().getTitle());
        assertNotNull(books.findById(bookId).orElseThrow().getPublisher());
    }

    @ParameterizedTest
    @ValueSource(strings = {"receive", "adjust"})
    void inventoryWritesRollBackFlushedChanges(String operation) {
        assertTrue(AopUtils.isAopProxy(inventoryService));
        doAnswer(inv -> {
            assertFalse(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            entityManager.flush();
            assertEquals(14, entityManager.createQuery(
                "select i.storeStock from Inventory i where i.id = :id",Integer.class)
                .setParameter("id",inventoryId).getSingleResult());
            throw new IllegalStateException("Simulated write failure");
        }).when(inventories).save(any(Inventory.class));
        if (operation.equals("receive")) {
            var request = new ReceiveStockRequest();
            request.setBookId(bookId);
            request.setQuantity(4);
            request.setLocation("STORE");
            assertThrows(IllegalStateException.class, () -> inventoryService.receiveStock(request));
        } else {
            var request = new AdjustStockRequest();
            request.setBookId(bookId);
            request.setStoreStock(14);
            request.setWarehouseStock(8);
            assertThrows(IllegalStateException.class, () -> inventoryService.adjustStock(request));
        }
        var persisted = inventories.findById(inventoryId).orElseThrow();
        assertEquals(10,persisted.getStoreStock());
        assertEquals(5,persisted.getWarehouseStock());
        assertNull(persisted.getLastReceivedDate());
    }

    @Test
    void saleAndAuditMovementRollBackTogetherWhenMovementPersistenceFails() {
        // A managed inventory update is flushed before the movement fails.
        var transactionRepository = movements;
        // A database constraint failure on the transaction's reference number exercises real persistence.
        String tooLongReference = "x".repeat(1000);
        assertThrows(RuntimeException.class, () -> inventoryService.sellStock(bookId,4,tooLongReference));
        assertEquals(10,inventories.findById(inventoryId).orElseThrow().getStoreStock());
        assertTrue(transactionRepository.findByInventoryIdOrderByExecutedAtDesc(inventoryId).isEmpty());
    }

    @Test
    void bookReadUsesReadOnlyTransactionAndReturnsMappedPublisher() {
        doAnswer(inv -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertTrue(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            return java.util.Optional.of(entityManager.find(Book.class,bookId));
        }).when(books).findById(bookId);
        var dto = bookService.getBookById(bookId);
        assertNotNull(dto.getPublisherName());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @Test
    void inventoryReadUsesReadOnlyTransaction() {
        doAnswer(inv -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertTrue(TransactionSynchronizationManager.isCurrentTransactionReadOnly());
            return java.util.Optional.of(entityManager.find(Inventory.class,inventoryId));
        }).when(inventories).findByBookId(bookId);
        assertEquals(10,inventoryService.getInventoryByBookId(bookId).getStoreStock());
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
    }

    @Test
    void writesCommitBeforeServiceReturnsAndQueriesSeeThem() {
        var request = new CreateBookRequest();
        request.setIsbn13("978" + UUID.randomUUID().toString().replace("-","").substring(0,10));
        request.setTitle("Created");
        var created = bookService.createBook(request);
        assertEquals("Created",books.findById(created.getId()).orElseThrow().getTitle());
        bookService.deleteBook(created.getId());
        assertFalse(books.existsById(created.getId()));

        var receive = new ReceiveStockRequest();
        receive.setBookId(bookId);
        receive.setQuantity(4);
        receive.setLocation("STORE");
        inventoryService.receiveStock(receive);
        assertEquals(14,inventories.findById(inventoryId).orElseThrow().getStoreStock());
        var adjust = new AdjustStockRequest();
        adjust.setBookId(bookId);
        adjust.setStoreStock(7);
        adjust.setWarehouseStock(9);
        inventoryService.adjustStock(adjust);
        assertEquals(7,inventories.findById(inventoryId).orElseThrow().getStoreStock());
        assertEquals(9,inventories.findById(inventoryId).orElseThrow().getWarehouseStock());
    }
}
