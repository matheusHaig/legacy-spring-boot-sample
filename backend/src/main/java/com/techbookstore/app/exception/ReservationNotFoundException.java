package com.techbookstore.app.exception;

public class ReservationNotFoundException extends ResourceNotFoundException {
    public ReservationNotFoundException(Long reservationId) {
        super("RESERVATION_NOT_FOUND", "Reservation not found: " + reservationId);
    }
}
