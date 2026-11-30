package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.Inventory;
import com.techbookstore.app.dto.*;

public final class InventoryMapper {
    private InventoryMapper() {}

    public static InventoryDto toDto(Inventory inventory) {
        if (inventory == null) return null;
        InventoryDto dto = new InventoryDto();

        dto.setId(inventory.getId());
        dto.setBookId(inventory.getBook().getId());
        dto.setBookTitle(inventory.getBook().getTitle());
        dto.setIsbn13(inventory.getBook().getIsbn13());
        dto.setStoreStock(inventory.getStoreStock());
        dto.setWarehouseStock(inventory.getWarehouseStock());
        dto.setReservedCount(inventory.getReservedCount());
        dto.setLocationCode(inventory.getLocationCode());
        dto.setReorderPoint(inventory.getReorderPoint());
        dto.setReorderQuantity(inventory.getReorderQuantity());
        dto.setLastReceivedDate(inventory.getLastReceivedDate());
        dto.setLastSoldDate(inventory.getLastSoldDate());
        dto.setTotalStock(inventory.getTotalStock());
        dto.setAvailableStock(inventory.getAvailableStock());
        dto.setLowStock(inventory.isLowStock());

        return dto;
    }
}
