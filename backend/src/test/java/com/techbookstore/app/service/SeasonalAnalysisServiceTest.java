package com.techbookstore.app.service;

import com.techbookstore.app.dto.InventoryAnalysisDto;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Month;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class SeasonalAnalysisServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private OrderRepository orderRepository;

    private SeasonalAnalysisService seasonalService;

    @BeforeEach
    void setUp() {
        seasonalService = new SeasonalAnalysisService();
    }

    @ParameterizedTest
    @CsvSource({
        "JANUARY,   1.1, 1.1, 1.1, MEDIUM",
        "FEBRUARY,  1.1, 1.1, 1.0, MEDIUM",
        "MARCH,     1.3, 1.0, 1.3, LOW",
        "APRIL,     1.3, 1.0, 1.2, LOW",
        "MAY,       0.9, 1.0, 1.0, LOW",
        "JUNE,      0.9, 0.9, 0.9, LOW",
        "JULY,      1.1, 0.9, 1.1, LOW",
        "AUGUST,    1.1, 1.0, 1.2, LOW",
        "SEPTEMBER, 1.4, 1.3, 1.4, HIGH",
        "OCTOBER,   1.4, 1.3, 1.3, HIGH",
        "NOVEMBER,  1.4, 1.0, 1.2, HIGH",
        "DECEMBER,  1.0, 1.0, 1.0, LOW"
    })
    void preservesEachMonthlyProfile(Month month, BigDecimal ordering, BigDecimal stock,
                                     BigDecimal forecast, String priority) {
        assertEquals(ordering, SeasonalAnalysisService.orderingMultiplier(month));
        assertEquals(stock, SeasonalAnalysisService.stockMultiplier(month));
        assertEquals(forecast, SeasonalAnalysisService.forecastMultiplier(month));
        assertEquals(priority, SeasonalAnalysisService.orderingSeasonalPriority(month));
    }

    @Test
    void testGenerateSeasonalInventoryTrend() {
        // When
        InventoryAnalysisDto.SeasonalInventoryTrend trend = seasonalService.generateSeasonalInventoryTrend();
        
        // Then
        assertNotNull(trend);
        assertNotNull(trend.getSeason());
        assertNotNull(trend.getExpectedDemandIncrease());
        assertNotNull(trend.getTopCategories());
        assertNotNull(trend.getRecommendation());
        
        assertTrue(trend.getExpectedDemandIncrease().compareTo(BigDecimal.ONE) >= 0);
        assertFalse(trend.getTopCategories().isEmpty());
    }

    @Test
    void testAnalyzeCategorySeasonality() {
        // Given
        String categoryCode = "JAVA";
        
        // When
        SeasonalAnalysisService.SeasonalCategoryAnalysis analysis = 
            seasonalService.analyzeCategorySeasonality(categoryCode);
        
        // Then
        assertNotNull(analysis);
        assertEquals(categoryCode, analysis.getCategoryCode());
        assertNotNull(analysis.getSeasonalIndices());
        assertNotNull(analysis.getPeakSeason());
        assertNotNull(analysis.getLowSeason());
        assertNotNull(analysis.getVolatility());
        
        // Should have seasonal indices for all seasons
        Map<String, BigDecimal> indices = analysis.getSeasonalIndices();
        assertTrue(indices.containsKey("SPRING"));
        assertTrue(indices.containsKey("SUMMER"));
        assertTrue(indices.containsKey("FALL"));
        assertTrue(indices.containsKey("WINTER"));
        
        // Volatility should be non-negative
        assertTrue(analysis.getVolatility().compareTo(BigDecimal.ZERO) >= 0);
    }

    @Test
    void testAnalyzeSeasonalPatterns() {
        // When
        Map<String, SeasonalAnalysisService.SeasonalCategoryAnalysis> patterns = 
            seasonalService.analyzeSeasonalPatterns();
        
        // Then
        assertNotNull(patterns);
        assertFalse(patterns.isEmpty());
        
        // Should contain major tech categories
        assertTrue(patterns.containsKey("JAVA"));
        assertTrue(patterns.containsKey("PYTHON"));
        assertTrue(patterns.containsKey("JAVASCRIPT"));
        
        // Each analysis should be valid
        for (SeasonalAnalysisService.SeasonalCategoryAnalysis analysis : patterns.values()) {
            assertNotNull(analysis.getCategoryCode());
            assertNotNull(analysis.getSeasonalIndices());
            assertNotNull(analysis.getPeakSeason());
            assertNotNull(analysis.getLowSeason());
        }
    }

    @Test
    void testGenerateSeasonalRecommendations() {
        // When
        List<SeasonalAnalysisService.SeasonalInventoryRecommendation> recommendations = 
            seasonalService.generateSeasonalRecommendations();
        
        // Then
        assertNotNull(recommendations);
        assertFalse(recommendations.isEmpty());
        
        // Check each recommendation
        for (SeasonalAnalysisService.SeasonalInventoryRecommendation rec : recommendations) {
            assertNotNull(rec.getCategoryCode());
            assertNotNull(rec.getCurrentSeason());
            assertNotNull(rec.getNextSeason());
            assertNotNull(rec.getRecommendedAction());
            assertNotNull(rec.getReason());
        }
    }

    @Test
    void testSeasonalIndicesAreValid() {
        // Test known categories
        String[] categories = {"JAVA", "PYTHON", "JAVASCRIPT", "DATABASE"};
        
        for (String category : categories) {
            SeasonalAnalysisService.SeasonalCategoryAnalysis analysis = 
                seasonalService.analyzeCategorySeasonality(category);
            
            Map<String, BigDecimal> indices = analysis.getSeasonalIndices();
            
            // All seasonal indices should be positive and reasonable (between 0.5 and 2.0)
            for (BigDecimal index : indices.values()) {
                assertTrue(index.compareTo(BigDecimal.valueOf(0.5)) >= 0, 
                          "Seasonal index too low: " + index);
                assertTrue(index.compareTo(BigDecimal.valueOf(2.0)) <= 0, 
                          "Seasonal index too high: " + index);
            }
        }
    }

    @Test
    void testUnknownCategoryHandling() {
        // Given
        String unknownCategory = "UNKNOWN_TECH";
        
        // When
        SeasonalAnalysisService.SeasonalCategoryAnalysis analysis = 
            seasonalService.analyzeCategorySeasonality(unknownCategory);
        
        // Then
        assertNotNull(analysis);
        assertEquals(unknownCategory, analysis.getCategoryCode());
        
        // Should have default seasonal pattern
        Map<String, BigDecimal> indices = analysis.getSeasonalIndices();
        assertEquals(4, indices.size()); // All four seasons
        assertNotNull(analysis.getPeakSeason());
        assertNotNull(analysis.getLowSeason());
    }
}
