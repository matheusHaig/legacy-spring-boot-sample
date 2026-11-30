package com.techbookstore.app.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import com.techbookstore.app.service.*;
import org.springframework.validation.annotation.Validated;

@RestController
@RequestMapping("/api/v1/reports")
@Validated
public class ReportBatchController {

    private static final Logger logger = LoggerFactory.getLogger(ReportBatchController.class);

    private final BatchProcessingService batchProcessingService;

    public ReportBatchController(BatchProcessingService batchProcessingService) {
        this.batchProcessingService = batchProcessingService;
    }

    /**
     * Trigger manual batch processing (for testing/emergency).
     *
     * @param batchType type of batch to run (daily, weekly, monthly)
     * @return batch execution status
     */
    @PostMapping("/admin/batch/{batchType}")
    public ResponseEntity<Map<String, String>> runManualBatch(@PathVariable String batchType) {
        logger.info("Running manual batch: {}", batchType);

        batchProcessingService.runManualBatch(batchType);

        Map<String, String> response = new HashMap<>();
        response.put("status", "SUCCESS");
        response.put("message", "Batch " + batchType + " executed successfully");
        response.put("timestamp", LocalDate.now().toString());

        return ResponseEntity.ok(response);

    }
}
