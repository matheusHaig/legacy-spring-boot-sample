package com.techbookstore.app.dto;

import java.math.BigDecimal;
import java.time.*;

public record OptimalStockSettingsDto(
    Long id,
    Long bookId,
    Integer optimalStockLevel,
    Integer reorderPoint,
    Integer safetyStock,
    Integer economicOrderQuantity,
    BigDecimal obsolescenceFactor,
    BigDecimal trendFactor,
    BigDecimal seasonalityFactor,
    LocalDate validFrom,
    LocalDate validTo
) {}
