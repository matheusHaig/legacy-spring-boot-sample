package com.techbookstore.app.mapper;

import com.techbookstore.app.dto.OptimalStockSettingsDto;
import com.techbookstore.app.entity.OptimalStockSettings;

public final class OptimalStockSettingsMapper {
    private OptimalStockSettingsMapper() {}
    public static OptimalStockSettingsDto toDto(OptimalStockSettings value) {
        return new OptimalStockSettingsDto(value.getId(), value.getBook() == null ? null : value.getBook().getId(), value.getOptimalStockLevel(), value.getReorderPoint(), value.getSafetyStock(), value.getEconomicOrderQuantity(), value.getObsolescenceFactor(), value.getTrendFactor(), value.getSeasonalityFactor(), value.getValidFrom(), value.getValidTo());
    }
}
