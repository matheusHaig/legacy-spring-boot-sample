package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerReportService {

    private static final Logger logger = LoggerFactory.getLogger(CustomerReportService.class);

    private final CustomerRepository customerRepository;

    public CustomerReportService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    /**
     * Generate customer analytics report.
     */
    public CustomerAnalyticsDto generateCustomerAnalytics() {
        logger.info("Generating customer analytics report");

        LocalDate reportDate = LocalDate.now();

        // Calculate basic metrics
        Integer totalCustomers = Math.toIntExact(customerRepository.count());
        Integer activeCustomers = Math.toIntExact(customerRepository.count()) - 5; // Mock calculation
        BigDecimal averageCustomerValue = new BigDecimal("5500.00"); // Mock data

        CustomerAnalyticsDto report = new CustomerAnalyticsDto(reportDate, totalCustomers,
                                                              activeCustomers, averageCustomerValue);

        // Add customer segments
        report.setSegments(generateCustomerSegments());

        // Add RFM analysis
        report.setRfmAnalysis(generateRFMAnalysis());

        // Add trends
        report.setTrends(generateCustomerTrends());

        return report;
    }

    private List<CustomerAnalyticsDto.CustomerSegment> generateCustomerSegments() {
        return Arrays.asList(
            new CustomerAnalyticsDto.CustomerSegment("Premium", 15, new BigDecimal("45000.00"), 25.0, "High-value customers"),
            new CustomerAnalyticsDto.CustomerSegment("Regular", 35, new BigDecimal("82000.00"), 58.3, "Standard customers"),
            new CustomerAnalyticsDto.CustomerSegment("New", 10, new BigDecimal("12000.00"), 16.7, "Recent customers")
        );
    }

    private CustomerAnalyticsDto.RFMAnalysis generateRFMAnalysis() {
        List<CustomerAnalyticsDto.RFMSegment> segments = Arrays.asList(
            new CustomerAnalyticsDto.RFMSegment("Champions", 5, 5, 5, 8),
            new CustomerAnalyticsDto.RFMSegment("Loyal", 4, 4, 4, 12),
            new CustomerAnalyticsDto.RFMSegment("Potential", 3, 3, 3, 15),
            new CustomerAnalyticsDto.RFMSegment("At Risk", 2, 2, 2, 10)
        );

        return new CustomerAnalyticsDto.RFMAnalysis(segments, 8, 12, 15, 10);
    }

    private CustomerAnalyticsDto.CustomerTrends generateCustomerTrends() {
        List<CustomerAnalyticsDto.CustomerTrendItem> newCustomers = new ArrayList<>();
        List<CustomerAnalyticsDto.CustomerTrendItem> returningCustomers = new ArrayList<>();

        LocalDate current = LocalDate.now().minusDays(30);
        for (int i = 0; i < 30; i++) {
            newCustomers.add(new CustomerAnalyticsDto.CustomerTrendItem(current, 1 + (int)(Math.random() * 3), new BigDecimal("1500.00")));
            returningCustomers.add(new CustomerAnalyticsDto.CustomerTrendItem(current, 3 + (int)(Math.random() * 5), new BigDecimal("3500.00")));
            current = current.plusDays(1);
        }

        return new CustomerAnalyticsDto.CustomerTrends(newCustomers, returningCustomers, 85.2, 14.8);
    }

    /**
     * Generate RFM analysis report.
     */
    public CustomerAnalyticsDto generateRFMAnalysisReport() {
        logger.info("Generating RFM analysis report");

        CustomerAnalyticsDto report = new CustomerAnalyticsDto();
        report.setRfmAnalysis(generateRFMAnalysis());

        return report;
    }

    /**
     * Generate customer segments report.
     */
    public CustomerAnalyticsDto generateCustomerSegmentsReport() {
        logger.info("Generating customer segments report");

        CustomerAnalyticsDto report = new CustomerAnalyticsDto();
        report.setSegments(generateCustomerSegments());

        return report;
    }
}
