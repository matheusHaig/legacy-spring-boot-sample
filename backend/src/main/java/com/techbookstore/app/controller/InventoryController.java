package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.InventoryDto;
import com.techbookstore.app.dto.InventoryReservationDto;
import com.techbookstore.app.dto.InventoryTransactionDto;
import com.techbookstore.app.entity.Inventory;
import com.techbookstore.app.exception.InventoryNotFoundException;
import com.techbookstore.app.repository.InventoryRepository;
import com.techbookstore.app.service.AdvancedInventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    private final AdvancedInventoryService advancedInventoryService;

    public InventoryController(InventoryRepository inventoryRepository, AdvancedInventoryService advancedInventoryService) {
        this.inventoryRepository = inventoryRepository;
        this.advancedInventoryService = advancedInventoryService;
    }

    @GetMapping
    public ResponseEntity<List<InventoryDto>> getAllInventory() {
        List<Inventory> inventories = inventoryRepository.findAll();
        List<InventoryDto> inventoryDtos = inventories.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<InventoryDto> getInventoryByBookId(@PathVariable Long bookId) {
        Optional<Inventory> inventory = inventoryRepository.findByBookId(bookId);
        if (inventory.isPresent()) {
            return ResponseEntity.ok(InventoryMapper.toDto(inventory.get()));
        } else {
            throw new InventoryNotFoundException(bookId);
        }
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<InventoryDto>> getInventoryAlerts() {
        List<Inventory> lowStockItems = inventoryRepository.findLowStockItems();
        List<InventoryDto> inventoryDtos = lowStockItems.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @GetMapping("/out-of-stock")
    public ResponseEntity<List<InventoryDto>> getOutOfStockItems() {
        List<Inventory> outOfStockItems = inventoryRepository.findOutOfStockItems();
        List<InventoryDto> inventoryDtos = outOfStockItems.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @PostMapping("/receive")
    public ResponseEntity<InventoryDto> receiveStock(@RequestBody ReceiveStockRequest request) {
        Optional<Inventory> inventoryOpt = inventoryRepository.findByBookId(request.getBookId());
        
        if (inventoryOpt.isPresent()) {
            Inventory inventory = inventoryOpt.get();
            
            if ("STORE".equals(request.getLocation())) {
                inventory.setStoreStock(inventory.getStoreStock() + request.getQuantity());
            } else {
                inventory.setWarehouseStock(inventory.getWarehouseStock() + request.getQuantity());
            }
            
            inventory.setLastReceivedDate(LocalDate.now());
            Inventory savedInventory = inventoryRepository.save(inventory);
            return ResponseEntity.ok(InventoryMapper.toDto(savedInventory));
        } else {
            throw new InventoryNotFoundException(request.getBookId());
        }
    }

    @PostMapping("/sell")
    public ResponseEntity<InventoryDto> sellStock(@Valid @RequestBody SellStockRequest request) {
        Inventory inventory = advancedInventoryService.sellStock(request.getBookId(), request.getQuantity(), null);
        return ResponseEntity.ok(InventoryMapper.toDto(inventory));
    }

    @PutMapping("/adjust")
    public ResponseEntity<InventoryDto> adjustStock(@RequestBody AdjustStockRequest request) {
        Optional<Inventory> inventoryOpt = inventoryRepository.findByBookId(request.getBookId());
        
        if (inventoryOpt.isPresent()) {
            Inventory inventory = inventoryOpt.get();
            inventory.setStoreStock(request.getStoreStock());
            inventory.setWarehouseStock(request.getWarehouseStock());
            Inventory savedInventory = inventoryRepository.save(inventory);
            return ResponseEntity.ok(InventoryMapper.toDto(savedInventory));
        } else {
            throw new InventoryNotFoundException(request.getBookId());
        }
    }

    // Request DTOs

    // New endpoints for advanced inventory management

    @GetMapping("/{inventoryId}/transactions")
    public ResponseEntity<List<InventoryTransactionDto>> getTransactionHistory(@PathVariable Long inventoryId) {
        List<InventoryTransactionDto> transactions = advancedInventoryService.getTransactionHistory(inventoryId);
        return ResponseEntity.ok(transactions);
    }

    @GetMapping("/{inventoryId}/reservations")
    public ResponseEntity<List<InventoryReservationDto>> getActiveReservations(@PathVariable Long inventoryId) {
        List<InventoryReservationDto> reservations = advancedInventoryService.getActiveReservations(inventoryId);
        return ResponseEntity.ok(reservations);
    }

    @PostMapping("/transfers")
    public ResponseEntity<TransferResult> transferStock(
            @RequestBody StockTransferRequest request) {
        TransferResult result = advancedInventoryService.transferStock(request);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationResult> reserveStock(
            @RequestBody StockReservationRequest request) {
        ReservationResult result = advancedInventoryService.reserveStock(request);
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/reservations/{reservationId}")
    public ResponseEntity<String> releaseReservation(@PathVariable Long reservationId) {
        advancedInventoryService.releaseReservation(reservationId);
        return ResponseEntity.ok("Reservation released successfully");
    }

    @PostMapping("/barcode-scan")
    public ResponseEntity<InventoryDto> processBarcodeScanned(@RequestBody BarcodeScanRequest request) {
        InventoryDto result = advancedInventoryService.processBarcodeScanned(request.getBarcode(), request.getOperation());
        return ResponseEntity.ok(result);
    }

    // Request DTOs for new endpoints

}
