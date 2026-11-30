package com.techbookstore.app.dto;

import java.util.List;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public class ConstraintOptimizationRequest {
    @NotEmpty public List<@NotNull @Positive Long> bookIds;
    @Positive public BigDecimal maxBudget;
    @Positive public Integer maxItems;
    public String priorityFocus;
}
