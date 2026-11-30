package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.InventoryReservation;
import com.techbookstore.app.dto.*;

public final class InventoryReservationMapper {
    private InventoryReservationMapper() {}

    public static InventoryReservationDto toDto(InventoryReservation reservation) {
        if (reservation == null) return null;
        InventoryReservationDto dto = new InventoryReservationDto();

        dto.setId(reservation.getId());
        dto.setInventoryId(reservation.getInventory().getId());
        dto.setBookTitle(reservation.getInventory().getBook().getTitle());
        dto.setOrderId(reservation.getOrderId());
        dto.setCustomerId(reservation.getCustomerId());
        dto.setReservedQuantity(reservation.getReservedQuantity());
        dto.setReservationType(reservation.getReservationType());
        dto.setReservedUntil(reservation.getReservedUntil());
        dto.setStatus(reservation.getStatus());
        dto.setCreatedAt(reservation.getCreatedAt());
        dto.setReleasedAt(reservation.getReleasedAt());

        return dto;
    }
}
