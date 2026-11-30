package com.techbookstore.app.service;

import com.techbookstore.app.entity.TechTrendAnalysis;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TechTrendAnalysisServiceTest {
    private final TechTrendAnalysisRepository trends = mock(TechTrendAnalysisRepository.class);
    private final TechTrendAnalysisService service = new TechTrendAnalysisService(
        mock(TechCategoryRepository.class), trends, mock(TechRelationshipRepository.class),
        mock(TechPredictionRepository.class), mock(OrderRepository.class), mock(BookRepository.class));

    @Test
    void emptyReportHasZeroGrowthAndRevenue() {
        var report = assertDoesNotThrow(service::generateTechTrendReport);
        var overview = (Map<?, ?>) report.get("marketOverview");
        assertEquals(new BigDecimal("0.00"), overview.get("averageGrowthRate"));
        assertEquals(BigDecimal.ZERO, overview.get("totalMarketRevenue"));
        assertEquals(0, overview.get("totalCategories"));
        assertEquals(List.of(), report.get("categoryAnalysis"));
        assertEquals(List.of(), report.get("investmentRecommendations"));
    }

    @Test
    void nullGrowthRatesKeepOriginalDenominator() {
        var first = analysis("12.50", "100");
        var second = analysis(null, "200");
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(List.of(first, second));
        var overview = (Map<?, ?>) assertDoesNotThrow(service::generateTechTrendReport).get("marketOverview");
        assertEquals(new BigDecimal("6.25"), overview.get("averageGrowthRate"));
        assertEquals(new BigDecimal("300"), overview.get("totalMarketRevenue"));
    }

    @Test
    void allNullGrowthRatesReturnZero() {
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(List.of(analysis(null, null)));
        var overview = (Map<?, ?>) assertDoesNotThrow(service::generateTechTrendReport).get("marketOverview");
        assertEquals(new BigDecimal("0.00"), overview.get("averageGrowthRate"));
    }

    @Test
    void validGrowthRatesKeepAverageAndRounding() {
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(
            List.of(analysis("10.01", "100"), analysis("20.00", "200")));
        var overview = (Map<?, ?>) service.generateTechTrendReport().get("marketOverview");
        assertEquals(new BigDecimal("15.01"), overview.get("averageGrowthRate"));
        assertEquals(new BigDecimal("300"), overview.get("totalMarketRevenue"));
    }

    private TechTrendAnalysis analysis(String growth, String revenue) {
        var analysis = new TechTrendAnalysis();
        analysis.setGrowthRate(growth == null ? null : new BigDecimal(growth));
        analysis.setTotalRevenue(revenue == null ? null : new BigDecimal(revenue));
        return analysis;
    }
}
