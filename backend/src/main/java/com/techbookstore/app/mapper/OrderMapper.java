package com.techbookstore.app.mapper;

import com.techbookstore.app.mapper.*;
import com.techbookstore.app.entity.Order;
import java.util.stream.Collectors;
import com.techbookstore.app.dto.*;

public final class OrderMapper {
    private OrderMapper() {}

    public static OrderDto toDto(Order order) {
        if (order == null) return null;
        OrderDto dto = new OrderDto();

        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setCustomerId(order.getCustomerId());
        dto.setStatus(order.getStatus() != null ? order.getStatus().toString() : null);
        dto.setType(order.getType() != null ? order.getType().toString() : null);
        dto.setPaymentMethod(order.getPaymentMethod() != null ? order.getPaymentMethod().toString() : null);
        dto.setTotalAmount(order.getTotalAmount());
        dto.setOrderDate(order.getOrderDate());
        dto.setConfirmedDate(order.getConfirmedDate());
        dto.setShippedDate(order.getShippedDate());
        dto.setDeliveredDate(order.getDeliveredDate());
        dto.setNotes(order.getNotes());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());
        dto.setOrderItems(order.getOrderItems().stream()
                .map(OrderItemMapper::toDto)
                .collect(Collectors.toList()));

        return dto;
    }
}
