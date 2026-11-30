package com.techbookstore.app.controller;

import com.techbookstore.app.service.*;
import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import jakarta.validation.Valid;
import com.techbookstore.app.dto.OrderSuggestionDto;
import com.techbookstore.app.entity.OptimalStockSettings;
import com.techbookstore.app.service.OptimalStockCalculatorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for inventory optimization functionality
 * 在庫最適化機能のRESTコントローラー
 */
@RestController
@RequestMapping("/api/v1/optimization")
public class OptimizationController {

    private final OptimalStockCalculatorService optimalStockCalculatorService;
    private final IntelligentOrderingService intelligentOrderingService;

    private final OrderConstraintService orderConstraintService;

    public OptimizationController(
            OptimalStockCalculatorService optimalStockCalculatorService,
            IntelligentOrderingService intelligentOrderingService,
            OrderConstraintService orderConstraintService) {
        this.optimalStockCalculatorService = optimalStockCalculatorService;
        this.intelligentOrderingService = intelligentOrderingService;
        this.orderConstraintService = orderConstraintService;
    }

    /**
     * Get optimal stock level for a specific book
     * GET /api/v1/optimization/optimal-stock/{bookId}
     */
    @GetMapping("/optimal-stock/{bookId}")
    public ResponseEntity<OptimalStockDto> getOptimalStock(@PathVariable Long bookId) {
        OptimalStockDto optimalStock = optimalStockCalculatorService.calculateOptimalStock(bookId);
        return ResponseEntity.ok(optimalStock);
    }

    /**
     * Save optimal stock settings
     * POST /api/v1/optimization/optimal-stock
     */
    @PostMapping("/optimal-stock")
    public ResponseEntity<OptimalStockSettingsDto> saveOptimalStockSettings(@RequestBody OptimalStockDto dto) {
        OptimalStockSettings settings = optimalStockCalculatorService.saveOptimalStockSettings(dto);
        return ResponseEntity.ok(OptimalStockSettingsMapper.toDto(settings));
    }

    /**
     * Get intelligent order suggestions
     * POST /api/v1/optimization/order-suggestions
     */
    @PostMapping("/order-suggestions")
    public ResponseEntity<OrderSuggestionDto> getIntelligentOrderSuggestions(
            @Valid @RequestBody OrderSuggestionsRequest request) {
        
        List<Long> bookIds = request.bookIds;
        String orderType = request.orderType == null ? "OPTIMIZED" : request.orderType;
        
        OrderSuggestionDto suggestion = intelligentOrderingService.generateOrderSuggestions(bookIds, orderType);
        return ResponseEntity.ok(suggestion);
    }

    /**
     * Get simple order suggestions (legacy endpoint)
     * POST /api/v1/optimization/order-suggestions-simple
     */
    @PostMapping("/order-suggestions-simple")
    public ResponseEntity<List<OptimalStockDto>> getOrderSuggestions(@RequestBody List<Long> bookIds) {
        return ResponseEntity.ok(optimalStockCalculatorService.getOrderSuggestions(bookIds));
    }

    /**
     * Get books that need reordering
     * GET /api/v1/optimization/reorder-needed
     */
    @GetMapping("/reorder-needed")
    public ResponseEntity<List<OptimalStockDto>> getBooksNeedingReorder() {
        List<OptimalStockDto> booksNeedingReorder = optimalStockCalculatorService.getBooksNeedingReorder();
        return ResponseEntity.ok(booksNeedingReorder);
    }

    /**
     * Get constraint analysis summary
     * GET /api/v1/optimization/constraint-analysis
     */
    @GetMapping("/constraint-analysis")
    public ResponseEntity<OptimizationPayloads.ConstraintAnalysis> getConstraintAnalysis() {
        return ResponseEntity.ok(orderConstraintService.getConstraintAnalysis());
    }

    /**
     * Advanced constraint optimization
     * POST /api/v1/optimization/constraint-optimize
     */
    @PostMapping("/constraint-optimize")
    public ResponseEntity<OptimizationResult> optimizeWithConstraints(
            @Valid @RequestBody ConstraintOptimizationRequest request) {
        return ResponseEntity.ok(orderConstraintService.optimizeWithConstraints(request));
    }

    /**
     * Bulk calculate optimal stock for multiple books
     * POST /api/v1/optimization/bulk-calculate
     */
    @PostMapping("/bulk-calculate")
    public ResponseEntity<List<OptimalStockDto>> bulkCalculateOptimalStock(@RequestBody List<Long> bookIds) {
        return ResponseEntity.ok(optimalStockCalculatorService.calculateOptimalStocks(bookIds));
    }
}
