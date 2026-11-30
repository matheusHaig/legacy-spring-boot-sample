package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.dto.InventoryTransactionDto;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.InventoryRepository;
import com.techbookstore.app.repository.InventoryReservationRepository;
import com.techbookstore.app.repository.InventoryTransactionRepository;
import com.techbookstore.app.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdvancedInventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryTransactionRepository transactionRepository;

    @Mock
    private InventoryReservationRepository reservationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdvancedInventoryService advancedInventoryService;

    private Inventory testInventory;
    private User testUser;
    private Book testBook;

    @BeforeEach
    void setUp() {
        // Setup test data
        testUser = new User("testuser", "Test User", "test@example.com", "STAFF");
        testUser.setId(1L);

        testBook = new Book();
        testBook.setId(1L);
        testBook.setTitle("Test Book");

        testInventory = new Inventory(testBook);
        testInventory.setId(1L);
        testInventory.setStoreStock(10);
        testInventory.setWarehouseStock(5);
        testInventory.setReservedCount(0);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void shouldRejectInvalidQuantities_withoutWritingStock(Integer quantity) {
        StockTransferRequest transfer = new StockTransferRequest();
        transfer.setQuantity(quantity);
        StockReservationRequest reservation = new StockReservationRequest();
        reservation.setQuantity(quantity);

        assertThrows(IllegalArgumentException.class, () -> advancedInventoryService.sellStock(1L, quantity, null));
        assertThrows(IllegalArgumentException.class, () -> advancedInventoryService.transferStock(transfer));
        assertThrows(IllegalArgumentException.class, () -> advancedInventoryService.reserveStock(reservation));
        verifyNoInteractions(inventoryRepository, transactionRepository, reservationRepository);
    }

    @Test
    void shouldRejectUnknownTransferDirection_beforeChangingStock() {
        StockTransferRequest request = new StockTransferRequest();
        request.setQuantity(3);
        request.setTransferType("UNKNOWN");
        assertThrows(IllegalArgumentException.class, () -> advancedInventoryService.transferStock(request));
        verifyNoInteractions(inventoryRepository, transactionRepository);
    }

    @Test
    void transferStock_StoreToWarehouse_Success() {
        // Arrange
        StockTransferRequest request = new StockTransferRequest();
        request.setInventoryId(1L);
        request.setTransferType("STORE_TO_WAREHOUSE");
        request.setQuantity(3);
        request.setReason("Transfer test");

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(testInventory));
        when(userRepository.findByUsername("system")).thenReturn(Optional.of(testUser));
        when(inventoryRepository.save(any(Inventory.class))).thenReturn(testInventory);
        when(transactionRepository.save(any(InventoryTransaction.class))).thenReturn(new InventoryTransaction());

        // Act
        TransferResult result = advancedInventoryService.transferStock(request);

        // Assert
        assertTrue(result.isSuccess());
        assertEquals("Transfer completed successfully", result.getMessage());
        assertEquals(7, testInventory.getStoreStock()); // 10 - 3
        assertEquals(8, testInventory.getWarehouseStock()); // 5 + 3
        
        verify(inventoryRepository).save(testInventory);
        verify(transactionRepository).save(any(InventoryTransaction.class));
    }

    @Test
    void reserveStock_Success() {
        // Arrange
        StockReservationRequest request = new StockReservationRequest();
        request.setInventoryId(1L);
        request.setOrderId(100L);
        request.setQuantity(2);
        request.setReservationType("ORDER");

        InventoryReservation savedReservation = new InventoryReservation(testInventory, 2, "ORDER");
        savedReservation.setId(1L);
        savedReservation.setOrderId(100L);

        when(inventoryRepository.findById(1L)).thenReturn(Optional.of(testInventory));
        when(userRepository.findByUsername("system")).thenReturn(Optional.of(testUser));
        when(reservationRepository.save(any(InventoryReservation.class))).thenReturn(savedReservation);
        when(inventoryRepository.save(any(Inventory.class))).thenReturn(testInventory);
        when(transactionRepository.save(any(InventoryTransaction.class))).thenReturn(new InventoryTransaction());

        // Act
        ReservationResult result = advancedInventoryService.reserveStock(request);

        // Assert
        assertTrue(result.isSuccess());
        assertEquals("Reservation created successfully", result.getMessage());
        assertEquals(2, testInventory.getReservedCount());
        
        verify(reservationRepository).save(any(InventoryReservation.class));
        verify(inventoryRepository).save(testInventory);
        verify(transactionRepository).save(any(InventoryTransaction.class));
    }

    @Test
    void getTransactionHistory_ReturnsTransactions() {
        // Arrange
        List<InventoryTransaction> transactions = new ArrayList<>();
        InventoryTransaction transaction = new InventoryTransaction(testInventory, TransactionType.RECEIVE, 5, 0, 5, testUser);
        transaction.setId(1L);
        transactions.add(transaction);

        when(transactionRepository.findByInventoryIdOrderByExecutedAtDesc(1L)).thenReturn(transactions);

        // Act
        List<InventoryTransactionDto> result = advancedInventoryService.getTransactionHistory(1L);

        // Assert
        assertEquals(1, result.size());
        assertEquals("RECEIVE", result.get(0).getType());
        assertEquals(5, result.get(0).getQuantity());
    }

    @Test
    void releaseReservation_Success() {
        // Arrange
        InventoryReservation reservation = new InventoryReservation(testInventory, 2, "ORDER");
        reservation.setId(1L);
        reservation.setStatus("ACTIVE");

        when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(any(InventoryReservation.class))).thenReturn(reservation);
        when(inventoryRepository.save(any(Inventory.class))).thenReturn(testInventory);

        testInventory.setReservedCount(2);

        // Act
        advancedInventoryService.releaseReservation(1L);

        // Assert
        assertEquals("RELEASED", reservation.getStatus());
        assertNotNull(reservation.getReleasedAt());
        assertEquals(0, testInventory.getReservedCount());
        
        verify(reservationRepository).save(reservation);
        verify(inventoryRepository).save(testInventory);
    }

    @Test
    void saleDebitsStoreAndRecordsApprovedMovement() {
        testInventory.setReservedCount(3);
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        when(inventoryRepository.save(testInventory)).thenReturn(testInventory);
        var result = advancedInventoryService.sellStock(1L, 4, "SALE-1");
        assertSame(testInventory, result);
        assertEquals(6, result.getStoreStock());
        assertEquals(5, result.getWarehouseStock());
        assertEquals(3, result.getReservedCount());
        assertEquals(8, result.getAvailableStock());
        assertEquals(java.time.LocalDate.now(), result.getLastSoldDate());
        var movement = org.mockito.ArgumentCaptor.forClass(InventoryTransaction.class);
        verify(transactionRepository).save(movement.capture());
        assertEquals(TransactionType.SELL, movement.getValue().getType());
        assertEquals(TransactionStatus.APPROVED, movement.getValue().getStatus());
        assertEquals(4, movement.getValue().getQuantity());
        assertEquals(15, movement.getValue().getBeforeQuantity());
        assertEquals(11, movement.getValue().getAfterQuantity());
        assertEquals("SALE-1", movement.getValue().getReferenceNumber());
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"2,8,0,5", "10,0,8,3"})
    void insufficientStoreOrAvailableStockDoesNotMutateInventory(int store, int warehouse, int reserved, int quantity) {
        testInventory.setStoreStock(store);
        testInventory.setWarehouseStock(warehouse);
        testInventory.setReservedCount(reserved);
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        assertThrows(com.techbookstore.app.exception.InsufficientInventoryException.class,
            () -> advancedInventoryService.sellStock(1L, quantity, null));
        assertEquals(store, testInventory.getStoreStock());
        assertEquals(warehouse, testInventory.getWarehouseStock());
        assertEquals(reserved, testInventory.getReservedCount());
        assertNull(testInventory.getLastSoldDate());
        verify(inventoryRepository, never()).save(any());
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void inventoryQueriesUseExistingRepositoryFilters() {
        var expected = List.of(testInventory);
        when(inventoryRepository.findAll()).thenReturn(expected);
        when(inventoryRepository.findLowStockItems()).thenReturn(expected);
        when(inventoryRepository.findOutOfStockItems()).thenReturn(expected);
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        assertSame(expected, advancedInventoryService.getAllInventory());
        assertSame(expected, advancedInventoryService.getInventoryAlerts());
        assertSame(expected, advancedInventoryService.getOutOfStockItems());
        assertSame(testInventory, advancedInventoryService.getInventoryByBookId(1L));
        verify(inventoryRepository).findAll();
        verify(inventoryRepository).findLowStockItems();
        verify(inventoryRepository).findOutOfStockItems();
        verify(inventoryRepository).findByBookId(1L);
        verify(inventoryRepository, never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @org.junit.jupiter.params.provider.ValueSource(strings = {"STORE", "WAREHOUSE", "OTHER"})
    void receivingPreservesLocationFallbackAndUpdatesDate(String location) {
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        when(inventoryRepository.save(testInventory)).thenReturn(testInventory);
        var request = new ReceiveStockRequest();
        request.setBookId(1L);
        request.setQuantity(4);
        request.setLocation(location);
        var result = advancedInventoryService.receiveStock(request);
        assertEquals("STORE".equals(location) ? 14 : 10, result.getStoreStock());
        assertEquals("STORE".equals(location) ? 5 : 9, result.getWarehouseStock());
        assertEquals(java.time.LocalDate.now(), result.getLastReceivedDate());
        assertNull(result.getLastSoldDate());
        verify(inventoryRepository).save(testInventory);
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void adjustmentReplacesBothLevelsAndPreservesOtherInventoryFields() {
        testInventory.setReservedCount(2);
        var received = java.time.LocalDate.of(2026, 1, 1);
        testInventory.setLastReceivedDate(received);
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        when(inventoryRepository.save(testInventory)).thenReturn(testInventory);
        var request = new AdjustStockRequest();
        request.setBookId(1L);
        request.setStoreStock(7);
        request.setWarehouseStock(9);
        var result = advancedInventoryService.adjustStock(request);
        assertEquals(7, result.getStoreStock());
        assertEquals(9, result.getWarehouseStock());
        assertEquals(2, result.getReservedCount());
        assertEquals(14, result.getAvailableStock());
        assertEquals(received, result.getLastReceivedDate());
        verify(inventoryRepository).save(testInventory);
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void missingInventoryRejectsQueriesAndAllMovementsWithoutWrites() {
        var receive = new ReceiveStockRequest();
        receive.setBookId(1L);
        var adjust = new AdjustStockRequest();
        adjust.setBookId(1L);
        assertThrows(com.techbookstore.app.exception.InventoryNotFoundException.class,
            () -> advancedInventoryService.getInventoryByBookId(1L));
        assertThrows(com.techbookstore.app.exception.InventoryNotFoundException.class,
            () -> advancedInventoryService.receiveStock(receive));
        assertThrows(com.techbookstore.app.exception.InventoryNotFoundException.class,
            () -> advancedInventoryService.adjustStock(adjust));
        assertThrows(com.techbookstore.app.exception.InventoryNotFoundException.class,
            () -> advancedInventoryService.sellStock(1L, 4, null));
        verify(inventoryRepository, never()).save(any());
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void concurrentSaleFailurePropagatesWithoutSavingMovement() {
        when(inventoryRepository.findByBookId(1L)).thenReturn(Optional.of(testInventory));
        when(inventoryRepository.save(testInventory))
            .thenThrow(new org.springframework.dao.OptimisticLockingFailureException("conflict"));
        assertThrows(org.springframework.dao.OptimisticLockingFailureException.class,
            () -> advancedInventoryService.sellStock(1L, 4, null));
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void inactiveReservationCannotBeReleasedOrChangeStock() {
        var reservation = new InventoryReservation(testInventory, 2, "ORDER");
        reservation.setStatus("RELEASED");
        when(reservationRepository.findById(1L)).thenReturn(Optional.of(reservation));
        assertThrows(IllegalArgumentException.class, () -> advancedInventoryService.releaseReservation(1L));
        assertEquals(0, testInventory.getReservedCount());
        verify(reservationRepository, never()).save(any());
        verify(inventoryRepository, never()).save(any());
    }

}
