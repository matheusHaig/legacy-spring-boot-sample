package com.techbookstore.app.dto;

import java.time.LocalDateTime;

/**
 * DTO for Inventory Transaction information
 */
public class InventoryTransactionDto {

    private Long id;
    private Long inventoryId;
    private String bookTitle;
    private String type;
    private Integer quantity;
    private Integer beforeQuantity;
    private Integer afterQuantity;
    private String reason;
    private String batchNumber;
    private String referenceNumber;
    private String executedByUsername;
    private String approvedByUsername;
    private LocalDateTime executedAt;
    private LocalDateTime approvedAt;
    private String status;

    public InventoryTransactionDto() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getInventoryId() { return inventoryId; }
    public void setInventoryId(Long inventoryId) { this.inventoryId = inventoryId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Integer getBeforeQuantity() { return beforeQuantity; }
    public void setBeforeQuantity(Integer beforeQuantity) { this.beforeQuantity = beforeQuantity; }

    public Integer getAfterQuantity() { return afterQuantity; }
    public void setAfterQuantity(Integer afterQuantity) { this.afterQuantity = afterQuantity; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String batchNumber) { this.batchNumber = batchNumber; }

    public String getReferenceNumber() { return referenceNumber; }
    public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }

    public String getExecutedByUsername() { return executedByUsername; }
    public void setExecutedByUsername(String executedByUsername) { this.executedByUsername = executedByUsername; }

    public String getApprovedByUsername() { return approvedByUsername; }
    public void setApprovedByUsername(String approvedByUsername) { this.approvedByUsername = approvedByUsername; }

    public LocalDateTime getExecutedAt() { return executedAt; }
    public void setExecutedAt(LocalDateTime executedAt) { this.executedAt = executedAt; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
