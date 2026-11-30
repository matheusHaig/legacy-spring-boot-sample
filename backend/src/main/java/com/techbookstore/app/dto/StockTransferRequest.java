package com.techbookstore.app.dto;

import com.techbookstore.app.mapper.*;

public class StockTransferRequest {
    private Long inventoryId;
    private String transferType; // STORE_TO_WAREHOUSE, WAREHOUSE_TO_STORE
    private Integer quantity;
    private String reason;

    // Getters and setters
    public Long getInventoryId() { return inventoryId; }
    public void setInventoryId(Long inventoryId) { this.inventoryId = inventoryId; }
    public String getTransferType() { return transferType; }
    public void setTransferType(String transferType) { this.transferType = transferType; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
