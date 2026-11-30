package com.techbookstore.app.mapper;

import com.techbookstore.app.dto.DemandForecastDto;
import com.techbookstore.app.entity.DemandForecast;

public final class DemandForecastMapper {
    private DemandForecastMapper() {}
    public static DemandForecastDto toDto(DemandForecast value) {
        return new DemandForecastDto(value.getId(), value.getBook() == null ? null : value.getBook().getId(), value.getForecastDate(), value.getPredictedDemand(), value.getAlgorithm(), value.getConfidence(), value.getParameters(), value.getCreatedAt());
    }
}
