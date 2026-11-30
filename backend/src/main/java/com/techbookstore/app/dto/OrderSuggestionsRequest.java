package com.techbookstore.app.dto;

import java.util.List;
import jakarta.validation.constraints.*;

public class OrderSuggestionsRequest {
    @NotEmpty public List<@NotNull @Positive Long> bookIds;
    public String orderType;
}
