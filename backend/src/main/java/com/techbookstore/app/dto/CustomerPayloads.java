package com.techbookstore.app.dto;

import java.util.*;
import java.time.*;
import com.fasterxml.jackson.annotation.*;

public final class CustomerPayloads {
    private CustomerPayloads() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomerStatsStats {
        public Long totalCustomers;
        public Long inactiveCustomers;
        public Long deletedCustomers;
        public Long activeCustomers;
    }
}
