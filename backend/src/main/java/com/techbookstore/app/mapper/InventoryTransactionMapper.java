package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.InventoryTransaction;
import com.techbookstore.app.dto.*;

public final class InventoryTransactionMapper {
    private InventoryTransactionMapper() {}

    public static InventoryTransactionDto toDto(InventoryTransaction transaction) {
        if (transaction == null) return null;
        InventoryTransactionDto dto = new InventoryTransactionDto();

        dto.setId(transaction.getId());
        dto.setInventoryId(transaction.getInventory().getId());
        dto.setBookTitle(transaction.getInventory().getBook().getTitle());
        dto.setType(transaction.getType() == null ? null : transaction.getType().name());
        dto.setQuantity(transaction.getQuantity());
        dto.setBeforeQuantity(transaction.getBeforeQuantity());
        dto.setAfterQuantity(transaction.getAfterQuantity());
        dto.setReason(transaction.getReason());
        dto.setBatchNumber(transaction.getBatchNumber());
        dto.setReferenceNumber(transaction.getReferenceNumber());
        dto.setExecutedByUsername(transaction.getExecutedBy() != null ? transaction.getExecutedBy().getUsername() : null);
        dto.setApprovedByUsername(transaction.getApprovedBy() != null ? transaction.getApprovedBy().getUsername() : null);
        dto.setExecutedAt(transaction.getExecutedAt());
        dto.setApprovedAt(transaction.getApprovedAt());
        dto.setStatus(transaction.getStatus() == null ? null : transaction.getStatus().name());

        return dto;
    }
}
