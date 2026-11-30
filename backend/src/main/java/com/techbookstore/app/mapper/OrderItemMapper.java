package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.OrderItem;
import com.techbookstore.app.dto.*;

public final class OrderItemMapper {
    private OrderItemMapper() {}

    public static OrderItemDto toDto(OrderItem orderItem) {
        if (orderItem == null) return null;
        OrderItemDto dto = new OrderItemDto();

        dto.setId(orderItem.getId());
        dto.setOrderId(orderItem.getOrder() != null ? orderItem.getOrder().getId() : null);
        dto.setBookId(orderItem.getBook() != null ? orderItem.getBook().getId() : null);
        dto.setBookTitle(orderItem.getBook() != null ? orderItem.getBook().getTitle() : null);
        dto.setBookIsbn13(orderItem.getBook() != null ? orderItem.getBook().getIsbn13() : null);
        dto.setQuantity(orderItem.getQuantity());
        dto.setUnitPrice(orderItem.getUnitPrice());
        dto.setTotalPrice(orderItem.getTotalPrice());

        return dto;
    }
}
