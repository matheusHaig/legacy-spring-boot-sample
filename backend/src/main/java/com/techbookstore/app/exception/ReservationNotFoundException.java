package com.techbookstore.app.exception;

public class ReservationNotFoundException extends ResourceNotFoundException {
    public ReservationNotFoundException(Long reservationId) {
        super("Reservation not found: " + reservationId);
    }
}
