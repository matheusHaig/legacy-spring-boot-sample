package com.techbookstore.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ReportFilters {
    public String category;
    public String categoryCode;
    public String level;
    public String publisher;
    public String status;
    public String timeRange;
    public String customerSegment;
    public Long bookId;
    public Long customerId;
    public LocalDate startDate;
    public LocalDate endDate;
}
