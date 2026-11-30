package com.techbookstore.app.dto;

import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.InventoryReservationDto;

public class ReservationResult {
    private boolean success;
    private String message;
    private InventoryReservationDto reservation;

    public ReservationResult(boolean success, String message, InventoryReservationDto reservation) {
        this.success = success;
        this.message = message;
        this.reservation = reservation;
    }

    // Getters and setters
    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public InventoryReservationDto getReservation() { return reservation; }
    public void setReservation(InventoryReservationDto reservation) { this.reservation = reservation; }
}
