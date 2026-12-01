package com.techbookstore.app.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DemandStatisticsTest {
    @Test
    void calculatesMeanAndPopulationDeviation() {
        assertEquals(0.0, DemandStatistics.mean(IntStream.empty()));
        assertEquals(1.5, DemandStatistics.mean(IntStream.of(1, 2)));
        assertEquals(0.5, DemandStatistics.populationStandardDeviation(new double[]{1, 2}, 1.5));
        assertEquals(1.0 / 3.0, DemandStatistics.coefficientOfVariation(new double[]{1, 2}, 1.5));
    }

    @Test
    void preservesXyzRoundingAndZeroBehavior() {
        assertEquals(BigDecimal.ZERO, ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of()));
        assertEquals(BigDecimal.ZERO, ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(-1, 1)));
        assertEquals(new BigDecimal("0.0000"), ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(5)));
        assertEquals(new BigDecimal("0.3333"), ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(1, 2)));
        assertEquals(new BigDecimal("0.5000"), ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(10001, 29999)));
        assertEquals(new BigDecimal("1.0000"), ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(0, 2)));
        assertEquals(new BigDecimal("-0.3333"), ABCXYZAnalysisService.calculateCoefficientOfVariation(List.of(-1, -2)));
        assertThrows(NullPointerException.class,
            () -> ABCXYZAnalysisService.calculateCoefficientOfVariation(Arrays.asList(1, null)));
    }

    @Test
    void preservesSeasonalVolatilityWithoutXyzRounding() {
        assertEquals(0.0, SeasonalAnalysisService.calculateSeasonalVolatility(Map.of()));
        assertEquals(0.0, SeasonalAnalysisService.calculateSeasonalVolatility(
            Map.of("WINTER", BigDecimal.valueOf(-1), "SUMMER", BigDecimal.valueOf(-2))));
        assertEquals(1.0 / 3.0, SeasonalAnalysisService.calculateSeasonalVolatility(
            Map.of("WINTER", BigDecimal.ONE, "SUMMER", BigDecimal.valueOf(2))));
    }
}
