package com.techbookstore.app.service;

import com.techbookstore.app.entity.TechTrendAnalysis;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TechTrendAnalysisServiceTest {
    private final TechTrendAnalysisRepository trends = mock(TechTrendAnalysisRepository.class);
    private final TechTrendAnalysisService service = new TechTrendAnalysisService(
        mock(TechCategoryRepository.class), trends, mock(TechRelationshipRepository.class));

    @Test
    void emptyReportHasZeroGrowthAndRevenue() {
        var report = assertDoesNotThrow(service::generateTechTrendReport);
        var overview = report.marketOverview;
        assertEquals(new BigDecimal("0.00"), overview.averageGrowthRate);
        assertEquals(BigDecimal.ZERO, overview.totalMarketRevenue);
        assertEquals(0, overview.totalCategories);
        assertEquals(List.of(), report.categoryAnalysis);
        assertEquals(List.of(), report.investmentRecommendations);
    }

    @Test
    void nullGrowthRatesKeepOriginalDenominator() {
        var first = analysis("12.50", "100");
        var second = analysis(null, "200");
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(List.of(first, second));
        var overview = assertDoesNotThrow(service::generateTechTrendReport).marketOverview;
        assertEquals(new BigDecimal("6.25"), overview.averageGrowthRate);
        assertEquals(new BigDecimal("300"), overview.totalMarketRevenue);
    }

    @Test
    void allNullGrowthRatesReturnZero() {
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(List.of(analysis(null, null)));
        var overview = assertDoesNotThrow(service::generateTechTrendReport).marketOverview;
        assertEquals(new BigDecimal("0.00"), overview.averageGrowthRate);
    }

    @Test
    void validGrowthRatesKeepAverageAndRounding() {
        when(trends.findLatestAnalysisForAllCategories()).thenReturn(
            List.of(analysis("10.01", "100"), analysis("20.00", "200")));
        var overview = service.generateTechTrendReport().marketOverview;
        assertEquals(new BigDecimal("15.01"), overview.averageGrowthRate);
        assertEquals(new BigDecimal("300"), overview.totalMarketRevenue);
    }

    private TechTrendAnalysis analysis(String growth, String revenue) {
        var analysis = new TechTrendAnalysis();
        analysis.setGrowthRate(growth == null ? null : new BigDecimal(growth));
        analysis.setTotalRevenue(revenue == null ? null : new BigDecimal(revenue));
        return analysis;
    }
}
