package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.OptimalStockSettings;
import com.techbookstore.app.entity.Inventory;
import com.techbookstore.app.dto.OptimalStockDto;
import com.techbookstore.app.repository.OptimalStockSettingsRepository;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.InventoryRepository;
import com.techbookstore.app.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Service for calculating optimal stock levels with tech-specific EOQ
 * 技術書特化EOQ計算サービス
 */
@Service
@Transactional
public class OptimalStockCalculatorService {

    private static final Logger logger = LoggerFactory.getLogger(OptimalStockCalculatorService.class);

    private final OptimalStockSettingsRepository optimalStockSettingsRepository;
    private final BookRepository bookRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    public OptimalStockCalculatorService(OptimalStockSettingsRepository optimalStockSettingsRepository, BookRepository bookRepository, InventoryRepository inventoryRepository, OrderRepository orderRepository) {
        this.optimalStockSettingsRepository = optimalStockSettingsRepository;
        this.bookRepository = bookRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Calculate optimal stock levels for a specific book
     * 特定書籍の最適在庫レベルを計算
     */
    @Transactional(readOnly = true)
    public List<OptimalStockDto> calculateOptimalStocks(List<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinctIds = bookIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, Book> books = distinctIds.isEmpty() ? Map.of() : bookRepository.findWithPublisherByIdIn(distinctIds)
            .stream().collect(Collectors.toMap(Book::getId, Function.identity()));
        Map<Long, Integer> stocks = currentStocks(books.keySet());
        Map<Long, Double> averageDemands = averageDemands(books.keySet());
        return bookIds.stream()
            .map(bookId -> {
                if (bookId == null) {
                    throw new IllegalArgumentException("The given id must not be null");
                }
                Book book = books.get(bookId);
                if (book == null) {
                    throw new RuntimeException("Book not found: " + bookId);
                }
                return calculateOptimalStock(book, stocks.getOrDefault(bookId, 0),
                    averageDemands.getOrDefault(bookId, 0.0));
            })
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OptimalStockDto> getOrderSuggestions(List<Long> bookIds) {
        return calculateOptimalStocks(bookIds).stream()
            .filter(stock -> ConstraintOptimizationService.needsReplenishment(stock.getStockStatus()))
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public OptimalStockDto calculateOptimalStock(Long bookId) {
        Book book = bookRepository.findById(bookId)
            .orElseThrow(() -> new RuntimeException("Book not found: " + bookId));

        // Get current inventory
        Optional<Inventory> inventoryOpt = inventoryRepository.findByBookId(bookId);
        int currentStock = inventoryOpt.map(Inventory::getTotalStock).orElse(0);
        double averageDemand = averageDemands(List.of(bookId)).getOrDefault(bookId, 0.0);
        return calculateOptimalStock(book, currentStock, averageDemand);
    }

    private OptimalStockDto calculateOptimalStock(Book book, int currentStock, double averageDemand) {
        Long bookId = book.getId();
        // Calculate EOQ with tech-specific adjustments
        EOQCalculationResult eoqResult = calculateTechSpecificEOQ(book, averageDemand);
        
        // Calculate safety stock
        int safetyStock = calculateSafetyStock(averageDemand);
        
        // Calculate reorder point
        int reorderPoint = calculateReorderPoint(eoqResult.getAverageDemand(), safetyStock);
        
        // Determine optimal stock level
        int optimalStockLevel = eoqResult.getEoq() + safetyStock;
        
        // Calculate factors
        BigDecimal obsolescenceFactor = calculateObsolescenceFactor(book);
        BigDecimal trendFactor = calculateTrendFactor(book);
        BigDecimal seasonalityFactor = SeasonalAnalysisService.stockMultiplier(LocalDate.now().getMonth());
        
        // Apply factor adjustments
        optimalStockLevel = (int) Math.round(optimalStockLevel * 
            obsolescenceFactor.multiply(trendFactor).multiply(seasonalityFactor).doubleValue());
        
        // Create DTO
        OptimalStockDto dto = new OptimalStockDto(bookId, book.getTitle(), currentStock, 
                                                 optimalStockLevel, reorderPoint, safetyStock);
        dto.setEconomicOrderQuantity(eoqResult.getEoq());
        dto.setObsolescenceFactor(obsolescenceFactor);
        dto.setTrendFactor(trendFactor);
        dto.setSeasonalityFactor(seasonalityFactor);
        dto.setValidFrom(LocalDate.now());
        
        // Determine stock status
        dto.setStockStatus(determineStockStatus(currentStock, optimalStockLevel, reorderPoint));
        
        // Calculate recommended order quantity if needed
        if (currentStock <= reorderPoint) {
            int recommendedOrderQuantity = Math.max(eoqResult.getEoq(), optimalStockLevel - currentStock);
            dto.setRecommendedOrderQuantity(recommendedOrderQuantity);
            BigDecimal sellingPrice = book.getSellingPrice();

            if (sellingPrice != null && sellingPrice.signum() >= 0) {
                dto.setEstimatedCost(calculateEstimatedCost(book, recommendedOrderQuantity));
                dto.setEstimatedRevenue(calculateEstimatedRevenue(book, recommendedOrderQuantity));
            }
        }
        
        logger.info("Calculated optimal stock for book {}: optimal={}, current={}, reorder={}", 
                   bookId, optimalStockLevel, currentStock, reorderPoint);
        
        return dto;
    }

    /**
     * Calculate tech-specific Economic Order Quantity (EOQ)
     * 技術書特化経済発注量計算
     */
    private EOQCalculationResult calculateTechSpecificEOQ(Book book, double averageDemand) {
        BigDecimal sellingPrice = book.getSellingPrice();

        if (sellingPrice == null || sellingPrice.signum() <= 0) {
            logger.warn("Invalid selling price for book {}", book.getId());
            return new EOQCalculationResult(1, averageDemand);
        }
        
        // Estimated ordering cost (fixed cost per order)
        double orderingCost = 50.0; // Base ordering cost
        
        // Holding cost per unit per year (percentage of book price)
        double holdingCostRate = 0.25; // 25% of book price
        double holdingCost = sellingPrice
                .multiply(BigDecimal.valueOf(holdingCostRate))
                .doubleValue();
        
        // Basic EOQ formula: sqrt(2 * D * S / H)
        // D = annual demand, S = ordering cost, H = holding cost per unit per year
        double annualDemand = averageDemand * 12;
        double basicEOQ = Math.sqrt((2 * annualDemand * orderingCost) / holdingCost);
        
        // Apply tech book specific adjustments
        double adjustedEOQ = applyTechBookAdjustments(basicEOQ, book);
        
        int finalEOQ = Math.max(1, (int) Math.round(adjustedEOQ));
        
        return new EOQCalculationResult(finalEOQ, averageDemand);
    }

    /**
     * Apply tech book specific adjustments to EOQ
     */
    private double applyTechBookAdjustments(double basicEOQ, Book book) {
        double adjustedEOQ = basicEOQ;
        
        // Volume discount adjustment (larger orders get better pricing)
        if (basicEOQ > 50) {
            adjustedEOQ *= 1.2; // Increase EOQ to take advantage of volume discounts
        }
        
        // Publication date adjustment (newer books have higher demand variability)
        if (book.getPublicationDate() != null && 
            book.getPublicationDate().isAfter(LocalDate.now().minusYears(1))) {
            adjustedEOQ *= 0.8; // Reduce EOQ for very new books due to uncertainty
        }
        
        // Price-based adjustment (expensive books should have lower EOQ)
        if (book.getSellingPrice().compareTo(BigDecimal.valueOf(100)) > 0) {
            adjustedEOQ *= 0.9; // Reduce EOQ for expensive books
        }
        
        return adjustedEOQ;
    }

    /**
     * Calculate safety stock based on demand variability
     */
    private int calculateSafetyStock(double averageDemand) {
        // Estimate variability from the assumed 30% coefficient of variation.
        double demandVariability = Math.max(1.0, averageDemand * 0.3);
        
        // Service level factor (Z-score for 95% service level)
        double serviceLevelFactor = 1.65;
        
        // Lead time (assumed 2 weeks for tech books)
        double leadTimeWeeks = 2.0;
        
        // Safety stock formula: Z * σ * sqrt(LT)
        double safetyStock = serviceLevelFactor * demandVariability * Math.sqrt(leadTimeWeeks / 4.0);
        
        return Math.max(1, (int) Math.round(safetyStock));
    }

    /**
     * Calculate reorder point
     */
    private int calculateReorderPoint(double averageDemand, int safetyStock) {
        // Lead time demand (average demand during lead time)
        double leadTimeDemand = averageDemand * (2.0 / 4.0); // 2 weeks out of 4 weeks/month
        
        // Reorder point = Lead time demand + Safety stock
        int reorderPoint = (int) Math.round(leadTimeDemand) + safetyStock;
        
        return Math.max(1, reorderPoint);
    }

    /**
     * Calculate obsolescence factor based on tech lifecycle
     */
    private BigDecimal calculateObsolescenceFactor(Book book) {
        // Check if obsolescence analysis exists
        try {
            // This would use the TechObsolescenceAnalysisService
            // For now, use a simplified approach based on publication date
            if (book.getPublicationDate() == null) {
                return BigDecimal.valueOf(0.9);
            }
            
            long yearsOld = LocalDate.now().getYear() - book.getPublicationDate().getYear();
            
            if (yearsOld <= 1) {
                return BigDecimal.valueOf(1.0); // New books, no obsolescence factor
            } else if (yearsOld <= 3) {
                return BigDecimal.valueOf(0.95); // Slight reduction for moderately old books
            } else if (yearsOld <= 5) {
                return BigDecimal.valueOf(0.85); // Significant reduction for older books
            } else {
                return BigDecimal.valueOf(0.70); // High obsolescence risk for very old books
            }
        } catch (Exception e) {
            logger.warn("Could not calculate obsolescence factor for book {}: {}", book.getId(), e.getMessage());
            return BigDecimal.valueOf(0.9);
        }
    }

    /**
     * Calculate trend factor based on technology trends
     */
    private BigDecimal calculateTrendFactor(Book book) {
        // Simplified trend factor - would integrate with TechTrendAnalysisService
        // For now, assume stable trends
        return BigDecimal.valueOf(1.0);
    }

    /**
     * Calculate average monthly demand for a book
     */
    private Map<Long, Double> averageDemands(Collection<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        LocalDate today = LocalDate.now();
        return orderRepository.sumQuantityByBookIdsAndOrderDateBetween(
                bookIds, today.minusMonths(12).atStartOfDay(), today.atStartOfDay())
            .stream().collect(Collectors.toMap(OrderRepository.BookDemand::getBookId,
                row -> row.getQuantity().intValue() / 12.0));
    }

    private Map<Long, Integer> currentStocks(Collection<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        return inventoryRepository.findByBookIdIn(bookIds).stream()
            .collect(Collectors.toMap(inventory -> inventory.getBook().getId(), Inventory::getTotalStock));
    }

    /**
     * Determine stock status based on current levels
     */
    private String determineStockStatus(int currentStock, int optimalStock, int reorderPoint) {
        if (currentStock <= reorderPoint) {
            return "REORDER_NEEDED";
        } else if (currentStock < optimalStock * 0.8) {
            return "UNDERSTOCK";
        } else if (currentStock > optimalStock * 1.2) {
            return "OVERSTOCK";
        } else {
            return "OPTIMAL";
        }
    }

    /**
     * Calculate estimated cost for recommended order
     */
    private BigDecimal calculateEstimatedCost(Book book, int quantity) {
        BigDecimal unitCost = book.getSellingPrice().multiply(BigDecimal.valueOf(0.7)); // Assume 70% cost ratio
        return unitCost.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate estimated revenue for recommended order
     */
    private BigDecimal calculateEstimatedRevenue(Book book, int quantity) {
        return book.getSellingPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Save optimal stock settings
     */
    public OptimalStockSettings saveOptimalStockSettings(OptimalStockDto dto) {
        Book book = bookRepository.findById(dto.getBookId())
            .orElseThrow(() -> new RuntimeException("Book not found: " + dto.getBookId()));
        
        OptimalStockSettings settings = new OptimalStockSettings(
            book, 
            dto.getOptimalStockLevel(), 
            dto.getReorderPoint(), 
            dto.getSafetyStock(), 
            dto.getEconomicOrderQuantity()
        );
        
        settings.setObsolescenceFactor(dto.getObsolescenceFactor());
        settings.setTrendFactor(dto.getTrendFactor());
        settings.setSeasonalityFactor(dto.getSeasonalityFactor());
        
        return optimalStockSettingsRepository.save(settings);
    }

    /**
     * Get books that need reordering
     */
    @Transactional(readOnly = true)
    public List<OptimalStockDto> getBooksNeedingReorder() {
        LocalDate today = LocalDate.now();
        return optimalStockSettingsRepository.findBooksNeedingReorder(today).stream()
            .map(row -> convertToDto(row.getSettings(), row.getCurrentStock()))
            .collect(Collectors.toList());
    }

    /**
     * Convert OptimalStockSettings to DTO
     */
    private OptimalStockDto convertToDto(OptimalStockSettings settings, int currentStock) {
        Book book = settings.getBook();
        
        OptimalStockDto dto = new OptimalStockDto(
            book.getId(), 
            book.getTitle(), 
            currentStock,
            settings.getOptimalStockLevel(), 
            settings.getReorderPoint(), 
            settings.getSafetyStock()
        );
        
        dto.setEconomicOrderQuantity(settings.getEconomicOrderQuantity());
        dto.setObsolescenceFactor(settings.getObsolescenceFactor());
        dto.setTrendFactor(settings.getTrendFactor());
        dto.setSeasonalityFactor(settings.getSeasonalityFactor());
        dto.setValidFrom(settings.getValidFrom());
        dto.setValidTo(settings.getValidTo());
        dto.setStockStatus(determineStockStatus(currentStock, settings.getOptimalStockLevel(), settings.getReorderPoint()));
        
        return dto;
    }

    /**
     * Calculate optimal levels for all books
     * For use in integrated analysis
     */
    @Transactional(readOnly = true)
    public List<com.techbookstore.app.dto.OptimalStockDto> calculateOptimalLevels() {
        logger.info("Calculating optimal levels for all books");
        
        List<Book> books = bookRepository.findAllWithPublisher();
        List<Long> bookIds = books.stream().map(Book::getId).toList();
        Map<Long, Integer> stocks = currentStocks(bookIds);
        Map<Long, Double> averageDemands = averageDemands(bookIds);
        return books.stream()
            .map(book -> {
                try {
                    OptimalStockDto optimalDto = calculateOptimalStock(book, stocks.getOrDefault(book.getId(), 0),
                        averageDemands.getOrDefault(book.getId(), 0.0));
                    
                    com.techbookstore.app.dto.OptimalStockDto level = new com.techbookstore.app.dto.OptimalStockDto();
                    level.setBookId(book.getId());
                    level.setBookTitle(book.getTitle());
                    level.setOptimalStock(optimalDto.getOptimalStockLevel());
                    level.setSafetyStock(optimalDto.getSafetyStock());
                    level.setReorderPoint(optimalDto.getReorderPoint());
                    
                    level.setCurrentStock(optimalDto.getCurrentStock());
                    
                    // Set calculation method and recommendation
                    level.setCalculationMethod("EOQ");
                    level.setLeadTimeDays(7); // Default lead time
                    
                    // Determine recommendation
                    Integer currentStock = level.getCurrentStock();
                    Integer optimalStock = level.getOptimalStock();
                    
                    if (currentStock < optimalStock * 0.8) {
                        level.setRecommendation("INCREASE");
                    } else if (currentStock > optimalStock * 1.2) {
                        level.setRecommendation("DECREASE");
                    } else {
                        level.setRecommendation("MAINTAIN");
                    }
                    
                    return level;
                } catch (Exception e) {
                    logger.warn("Failed to calculate optimal level for book {}: {}", book.getId(), e.getMessage());
                    return null;
                }
            })
            .filter(level -> level != null)
            .collect(Collectors.toList());
    }

    /**
     * Inner class for EOQ calculation results
     */
    private static class EOQCalculationResult {
        private final int eoq;
        private final double averageDemand;

        public EOQCalculationResult(int eoq, double averageDemand) {
            this.eoq = eoq;
            this.averageDemand = averageDemand;
        }

        public int getEoq() { return eoq; }
        public double getAverageDemand() { return averageDemand; }
    }
}
