package com.techbookstore.app.dto;

import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.InventoryDto;

public class TransferResult {
    private boolean success;
    private String message;
    private InventoryDto inventory;

    public TransferResult(boolean success, String message, InventoryDto inventory) {
        this.success = success;
        this.message = message;
        this.inventory = inventory;
    }

    // Getters and setters
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public InventoryDto getInventory() { return inventory; }
    public void setInventory(InventoryDto inventory) { this.inventory = inventory; }
}
