package com.techbookstore.app.dto;

import java.time.*;

public record DemandForecastDto(
    Long id,
    Long bookId,
    LocalDate forecastDate,
    Integer predictedDemand,
    String algorithm,
    Double confidence,
    String parameters,
    LocalDateTime createdAt
) {}
