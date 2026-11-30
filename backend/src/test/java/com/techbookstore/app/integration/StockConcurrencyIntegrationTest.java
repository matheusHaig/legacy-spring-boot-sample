package com.techbookstore.app.integration;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import com.techbookstore.app.service.AdvancedInventoryService;
import com.techbookstore.app.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "spring.sql.init.mode=never")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({OrderService.class, AdvancedInventoryService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class StockConcurrencyIntegrationTest {
    @Autowired private OrderService orderService;
    @Autowired private AdvancedInventoryService inventoryService;
    @Autowired private OrderRepository orderRepository;
    @Autowired private BookRepository bookRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private InventoryReservationRepository reservationRepository;
    @Autowired private InventoryTransactionRepository transactionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PlatformTransactionManager transactionManager;

    @Test
    void saleAndConfirmationCompete_withoutLostDebitOrOrphanMovement() throws Exception {
        Long[] ids = fixture(5, 4, 0);
        List<Throwable> outcomes = race(
            ignored -> inventoryRepository.findByBookId(ids[0]).orElseThrow(),
            ignored -> inventoryService.sellStock(ids[0], 4, null),
            ignored -> orderService.confirmOrder(ids[1])
        );
        assertOneConflict(outcomes);
        assertEquals(1, inventoryRepository.findByBookId(ids[0]).orElseThrow().getStoreStock());
        var movements = transactionRepository.findByInventoryIdOrderByExecutedAtDesc(ids[2]);
        assertEquals(1, movements.size());
        assertEquals(5, movements.get(0).getBeforeQuantity());
        assertEquals(1, movements.get(0).getAfterQuantity());
        assertEquals(outcomes.get(1) == null ? Order.OrderStatus.CONFIRMED : Order.OrderStatus.PENDING,
            orderRepository.findById(ids[1]).orElseThrow().getStatus());
    }

    @Test
    void sameOrderCannotBeConfirmedTwice() throws Exception {
        Long[] ids = fixture(10, 4, 0);
        List<Throwable> outcomes = race(ignored -> {
            orderRepository.findById(ids[1]).orElseThrow().getOrderItems().size();
            inventoryRepository.findByBookId(ids[0]).orElseThrow();
        }, ignored -> orderService.confirmOrder(ids[1]), ignored -> orderService.confirmOrder(ids[1]));
        assertOneConflict(outcomes);
        assertEquals(6, inventoryRepository.findByBookId(ids[0]).orElseThrow().getStoreStock());
        assertEquals(Order.OrderStatus.CONFIRMED, orderRepository.findById(ids[1]).orElseThrow().getStatus());
        var movements = transactionRepository.findByInventoryIdOrderByExecutedAtDesc(ids[2]);
        assertEquals(1, movements.size());
        assertEquals(orderRepository.findById(ids[1]).orElseThrow().getOrderNumber(),
            movements.get(0).getReferenceNumber());
    }

    @Test
    void concurrentReservationsCannotExceedAvailableStock() throws Exception {
        Long[] ids = fixture(5, 1, 0);
        Consumer<Integer> reserve = ignored -> {
            var request = new StockReservationRequest();
            request.setInventoryId(ids[2]);
            request.setQuantity(4);
            request.setReservationType("MANUAL");
            inventoryService.reserveStock(request);
        };
        assertOneConflict(race(ignored -> inventoryRepository.findById(ids[2]).orElseThrow(), reserve, reserve));
        Inventory inventory = inventoryRepository.findById(ids[2]).orElseThrow();
        assertEquals(4, inventory.getReservedCount());
        assertEquals(1, inventory.getAvailableStock());
        assertEquals(1, reservationRepository.findByInventoryIdAndStatus(ids[2], "ACTIVE").size());
        assertEquals(1, transactionRepository.findByInventoryIdOrderByExecutedAtDesc(ids[2]).size());
    }

    @Test
    void reservationCannotBeReleasedTwice() throws Exception {
        Long[] ids = fixture(10, 1, 2);
        Long reservationId = new TransactionTemplate(transactionManager).execute(status ->
            reservationRepository.saveAndFlush(new InventoryReservation(
                inventoryRepository.findById(ids[2]).orElseThrow(), 2, "MANUAL")).getId());
        Consumer<Integer> release = ignored -> inventoryService.releaseReservation(reservationId);
        assertOneConflict(race(ignored -> {
            reservationRepository.findById(reservationId).orElseThrow().getInventory().getReservedCount();
        }, release, release));
        assertEquals(0, inventoryRepository.findById(ids[2]).orElseThrow().getReservedCount());
        assertEquals("RELEASED", reservationRepository.findById(reservationId).orElseThrow().getStatus());
    }

    @Test
    void concurrentStatusChangesCannotOverwriteEachOther() throws Exception {
        Long[] ids = fixture(10, 1, 0);
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            orderRepository.findById(ids[1]).orElseThrow().setStatus(Order.OrderStatus.CONFIRMED);
        });
        List<Throwable> outcomes = race(
            ignored -> orderRepository.findById(ids[1]).orElseThrow(),
            ignored -> orderService.updateOrderStatus(ids[1], Order.OrderStatus.PICKING),
            ignored -> orderService.updateOrderStatus(ids[1], Order.OrderStatus.CANCELLED)
        );
        assertOneConflict(outcomes);
        assertEquals(outcomes.get(0) == null ? Order.OrderStatus.PICKING : Order.OrderStatus.CANCELLED,
            orderRepository.findById(ids[1]).orElseThrow().getStatus());
    }

    @Test
    void independentServiceInstancesCreateUniqueOrderNumbers() throws Exception {
        Long[] ids = fixture(10, 1, 0);
        String[] numbers = new String[2];
        Consumer<Integer> create = index -> {
            OrderService service = new OrderService(orderRepository, bookRepository, inventoryService);
            Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
            order.getOrderItems().add(new OrderItem(
                order, bookRepository.findById(ids[0]).orElseThrow(), 1, BigDecimal.TEN));
            numbers[index] = service.createOrder(order).getOrderNumber();
        };
        List<Throwable> outcomes = race(ignored -> {}, create, create);
        assertTrue(outcomes.stream().allMatch(result -> result == null), outcomes::toString);
        assertNotEquals(numbers[0], numbers[1]);
        for (String number : numbers) {
            assertTrue(number.startsWith("ORD-"));
            assertDoesNotThrow(() -> UUID.fromString(number.substring(4)));
            assertTrue(orderRepository.findByOrderNumber(number).isPresent());
        }
    }

    private Long[] fixture(int stock, int quantity, int reserved) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            if (userRepository.findByUsername("system").isEmpty()) {
                userRepository.save(new User("system", "System", "system@test.invalid", "SYSTEM"));
            }
            Book book = new Book(UUID.randomUUID().toString().substring(0, 13), "Concurrency");
            book.setSellingPrice(BigDecimal.TEN);
            bookRepository.saveAndFlush(book);
            Inventory inventory = new Inventory(book);
            inventory.setStoreStock(stock);
            inventory.setReservedCount(reserved);
            inventoryRepository.saveAndFlush(inventory);
            Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
            order.setOrderNumber("ORD-" + UUID.randomUUID());
            order.getOrderItems().add(new OrderItem(order, book, quantity, BigDecimal.TEN));
            orderRepository.saveAndFlush(order);
            return new Long[] {book.getId(), order.getId(), inventory.getId()};
        });
    }

    private List<Throwable> race(Consumer<Integer> load, Consumer<Integer> first,
                                 Consumer<Integer> second) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Consumer<Integer>> operations = List.of(first, second);
            List<Future<Throwable>> futures = java.util.stream.IntStream.range(0, 2)
                .mapToObj(index -> executor.submit((Callable<Throwable>) () -> {
                    try {
                        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                            load.accept(index);
                            try {
                                barrier.await(10, TimeUnit.SECONDS);
                            } catch (Exception ex) {
                                throw new IllegalStateException(ex);
                            }
                            operations.get(index).accept(index);
                        });
                        return null;
                    } catch (Throwable ex) {
                        return ex;
                    }
                })).toList();
            return java.util.Arrays.asList(
                futures.get(0).get(30, TimeUnit.SECONDS), futures.get(1).get(30, TimeUnit.SECONDS));
        }
    }

    private void assertOneConflict(List<Throwable> outcomes) {
        assertEquals(1, outcomes.stream().filter(result -> result == null).count(), outcomes::toString);
        Throwable failure = outcomes.stream().filter(result -> result != null).findFirst().orElseThrow();
        assertInstanceOf(OptimisticLockingFailureException.class, failure);
    }
}
