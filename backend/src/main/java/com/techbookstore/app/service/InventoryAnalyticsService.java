package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

import static com.techbookstore.app.service.AnalyticsCategorySupport.*;

@Service
@Transactional(readOnly = true)
public class InventoryAnalyticsService {

    private static final Logger logger = LoggerFactory.getLogger(InventoryAnalyticsService.class);

    private final InventoryRepository inventoryRepository;
    private final ABCXYZAnalysisService abcxyzAnalysisService;
    private final SeasonalAnalysisService seasonalAnalysisService;
    private final DeadStockAnalysisService deadStockAnalysisService;
    private final InventoryRiskAnalysisService inventoryRiskAnalysisService;

    public InventoryAnalyticsService(
            InventoryRepository inventoryRepository,
            ABCXYZAnalysisService abcxyzAnalysisService,
            SeasonalAnalysisService seasonalAnalysisService,
            DeadStockAnalysisService deadStockAnalysisService,
            InventoryRiskAnalysisService inventoryRiskAnalysisService) {
        this.inventoryRepository = inventoryRepository;
        this.abcxyzAnalysisService = abcxyzAnalysisService;
        this.seasonalAnalysisService = seasonalAnalysisService;
        this.deadStockAnalysisService = deadStockAnalysisService;
        this.inventoryRiskAnalysisService = inventoryRiskAnalysisService;
    }

    /**
     * Generate comprehensive inventory analysis - 詳細在庫分析
     */
    @Transactional(readOnly = false)
    public InventoryAnalysisDto generateInventoryAnalysis(String categoryCode, String analysisType) {
        logger.info("Generating inventory analysis for category: {}, type: {}", categoryCode, analysisType);

        LocalDate analysisDate = LocalDate.now();
        InventoryAnalysisDto analysis = new InventoryAnalysisDto(analysisDate,
                                                               calculateTotalInventoryItems(),
                                                               calculateTotalInventoryValue(),
                                                               calculateAverageInventoryTurnover());

        // Dead stock analysis
        analysis.setDeadStockItems(calculateDeadStockItems());
        analysis.setDeadStockValue(calculateDeadStockValue());

        // Detailed turnover analysis
        analysis.setTurnoverAnalysis(generateInventoryTurnoverAnalysis(categoryCode));

        // Dead stock detailed analysis
        analysis.setDeadStockAnalysis(deadStockAnalysisService.generateDeadStockAnalysis(categoryCode));

        // Tech obsolescence risk analysis
        analysis.setObsolescenceRisk(inventoryRiskAnalysisService.generateObsolescenceRiskAnalysis());

        // Stock level analysis
        analysis.setStockLevelAnalysis(generateStockLevelAnalysis(categoryCode));

        // Seasonal trend analysis
        analysis.setSeasonalTrend(generateSeasonalInventoryTrend());

        return analysis;
    }

    private Integer calculateTotalInventoryItems() {
        return Math.toIntExact(inventoryRepository.count());
    }

    private BigDecimal calculateTotalInventoryValue() {
        // Mock calculation - replace with actual repository query
        return new BigDecimal("125000.00");
    }

    private BigDecimal calculateAverageInventoryTurnover() {
        // Mock calculation - replace with actual repository query
        return new BigDecimal("4.2");
    }

    private Integer calculateDeadStockItems() {
        // Mock calculation - replace with actual repository query
        return 15;
    }

    private BigDecimal calculateDeadStockValue() {
        // Mock calculation - replace with actual repository query
        return new BigDecimal("8500.00");
    }

    private List<InventoryAnalysisDto.InventoryTurnoverItem> generateInventoryTurnoverAnalysis(String categoryCode) {
        logger.info("Generating inventory turnover analysis for category: {}", categoryCode);

        List<InventoryAnalysisDto.InventoryTurnoverItem> turnoverItems = new ArrayList<>();

        try {
            // Perform ABC/XYZ analysis for current date
            LocalDate analysisDate = LocalDate.now();
            List<ABCXYZAnalysis> abcxyzResults = abcxyzAnalysisService.getLatestAnalysis();

            // If no recent analysis exists, perform new analysis
            if (abcxyzResults.isEmpty()) {
                logger.info("No recent ABC/XYZ analysis found, performing new analysis");
                abcxyzResults = abcxyzAnalysisService.performAnalysis(analysisDate);
            }

            List<Long> bookIds = abcxyzResults.stream()
                .map(analysis -> analysis.getBook().getId())
                .distinct()
                .toList();
            Map<Long, Inventory> inventoryByBook = bookIds.isEmpty() ? Map.of()
                : inventoryRepository.findByBookIdIn(bookIds).stream()
                    .collect(Collectors.toMap(inventory -> inventory.getBook().getId(), Function.identity()));

            // Convert ABC/XYZ analysis to turnover items
            for (ABCXYZAnalysis analysis : abcxyzResults) {
                Book book = analysis.getBook();

                // Filter by category if specified
                if (categoryCode != null && !categoryCode.isEmpty()) {
                    // For now, skip category filtering since we don't have book categories properly linked
                    // In a real implementation, you would check book.getCategories() or similar
                }

                // Get current inventory
                Inventory inventory = inventoryByBook.get(book.getId());
                if (inventory != null) {
                    InventoryAnalysisDto.InventoryTurnoverItem item = new InventoryAnalysisDto.InventoryTurnoverItem(
                        book.getId(),
                        book.getTitle(),
                        determineCategoryCode(book), // Helper method to determine category code
                        inventory.getStoreStock() + inventory.getWarehouseStock(), // Total stock
                        analysis.getSalesContribution()
                    );

                    // Set additional fields
                    item.setDaysSinceLastSale(inventory.getDaysSinceLastSale() != null ?
                                            inventory.getDaysSinceLastSale() : 0);

                    // Calculate turnover category based on ABC/XYZ classification
                    String turnoverCategory = determineTurnoverCategory(
                        analysis.getAbcCategory(),
                        analysis.getXyzCategory()
                    );
                    item.setTurnoverCategory(turnoverCategory);

                    // Calculate annual revenue (mock calculation)
                    BigDecimal annualRevenue = analysis.getSalesContribution()
                        .multiply(BigDecimal.valueOf(1000)) // Scaling factor
                        .setScale(2, RoundingMode.HALF_UP);
                    item.setAnnualRevenue(annualRevenue);

                    turnoverItems.add(item);
                }
            }

            // Sort by sales contribution (descending)
            turnoverItems.sort((a, b) -> b.getTurnoverRate().compareTo(a.getTurnoverRate()));

            // Limit to top 50 for performance
            if (turnoverItems.size() > 50) {
                turnoverItems = turnoverItems.subList(0, 50);
            }

        } catch (Exception e) {
            logger.error("Error generating inventory turnover analysis", e);

            // Fallback to mock data
            turnoverItems.add(new InventoryAnalysisDto.InventoryTurnoverItem(1L, "Java: The Complete Reference",
                                                                            "JAVA", 25, new BigDecimal("5.2")));
            turnoverItems.add(new InventoryAnalysisDto.InventoryTurnoverItem(2L, "Python Crash Course",
                                                                            "PYTHON", 18, new BigDecimal("6.1")));
        }

        return turnoverItems;
    }

    private List<InventoryAnalysisDto.StockLevelItem> generateStockLevelAnalysis(String categoryCode) {
        // Mock implementation
        List<InventoryAnalysisDto.StockLevelItem> stockLevelItems = new ArrayList<>();

        stockLevelItems.add(new InventoryAnalysisDto.StockLevelItem(1L, "Java: The Complete Reference",
                                                                   25, 10, "NORMAL"));

        return stockLevelItems;
    }

    private InventoryAnalysisDto.SeasonalInventoryTrend generateSeasonalInventoryTrend() {
        logger.info("Generating seasonal inventory trend using SeasonalAnalysisService");

        try {
            return seasonalAnalysisService.generateSeasonalInventoryTrend();
        } catch (Exception e) {
            logger.error("Error generating seasonal trend analysis", e);

            // Fallback to mock data
            return new InventoryAnalysisDto.SeasonalInventoryTrend("FALL", new BigDecimal("1.25"),
                                                                  Arrays.asList("JAVA", "PYTHON", "JAVASCRIPT"));
        }
    }

    /**
     * Helper method to determine turnover category based on ABC/XYZ classification
     */
    private String determineTurnoverCategory(String abcCategory, String xyzCategory) {
        String combined = abcCategory + xyzCategory;

        switch (combined) {
            case "AX":
            case "AY":
                return "FAST";
            case "BX":
            case "BY":
                return "MEDIUM";
            case "CX":
            case "CY":
                return "SLOW";
            case "AZ":
            case "BZ":
            case "CZ":
                return "DEAD";
            default:
                return "MEDIUM";
        }
    }
}
