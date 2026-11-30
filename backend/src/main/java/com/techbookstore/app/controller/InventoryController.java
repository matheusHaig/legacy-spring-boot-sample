package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.InventoryDto;
import com.techbookstore.app.dto.InventoryReservationDto;
import com.techbookstore.app.dto.InventoryTransactionDto;
import com.techbookstore.app.entity.Inventory;
import com.techbookstore.app.service.AdvancedInventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final AdvancedInventoryService advancedInventoryService;

    public InventoryController(AdvancedInventoryService advancedInventoryService) {
        this.advancedInventoryService = advancedInventoryService;
    }

    @GetMapping
    public ResponseEntity<List<InventoryDto>> getAllInventory() {
        List<Inventory> inventories = advancedInventoryService.getAllInventory();
        List<InventoryDto> inventoryDtos = inventories.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<InventoryDto> getInventoryByBookId(@PathVariable Long bookId) {
        return ResponseEntity.ok(InventoryMapper.toDto(advancedInventoryService.getInventoryByBookId(bookId)));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<InventoryDto>> getInventoryAlerts() {
        List<Inventory> lowStockItems = advancedInventoryService.getInventoryAlerts();
        List<InventoryDto> inventoryDtos = lowStockItems.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @GetMapping("/out-of-stock")
    public ResponseEntity<List<InventoryDto>> getOutOfStockItems() {
        List<Inventory> outOfStockItems = advancedInventoryService.getOutOfStockItems();
        List<InventoryDto> inventoryDtos = outOfStockItems.stream()
                .map(InventoryMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(inventoryDtos);
    }

    @PostMapping("/receive")
    public ResponseEntity<InventoryDto> receiveStock(@RequestBody ReceiveStockRequest request) {
        return ResponseEntity.ok(InventoryMapper.toDto(advancedInventoryService.receiveStock(request)));
    }

    @PostMapping("/sell")
    public ResponseEntity<InventoryDto> sellStock(@Valid @RequestBody SellStockRequest request) {
        Inventory inventory = advancedInventoryService.sellStock(request.getBookId(), request.getQuantity(), null);
        return ResponseEntity.ok(InventoryMapper.toDto(inventory));
    }

    @PutMapping("/adjust")
    public ResponseEntity<InventoryDto> adjustStock(@RequestBody AdjustStockRequest request) {
        return ResponseEntity.ok(InventoryMapper.toDto(advancedInventoryService.adjustStock(request)));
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
