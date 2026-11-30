package com.techbookstore.app.service;

import com.techbookstore.app.dto.OrderDto;
import com.techbookstore.app.entity.Order;
import com.techbookstore.app.mapper.OrderMapper;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

/** Maps order associations while the persistence context is still open. */
@Service
@Transactional(readOnly = true)
public class OrderResponseService {
    private final OrderService orderService;

    public OrderResponseService(OrderService orderService) {
        this.orderService = orderService;
    }

    @Transactional
    public OrderDto createOrder(Order order) {
        return OrderMapper.toDto(orderService.createOrder(order));
    }

    @Transactional
    public OrderDto confirmOrder(Long orderId) {
        return OrderMapper.toDto(orderService.confirmOrder(orderId));
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, Order.OrderStatus newStatus) {
        return OrderMapper.toDto(orderService.updateOrderStatus(orderId, newStatus));
    }

    public Page<OrderDto> getOrdersWithFilters(Order.OrderStatus status,
                                          Order.OrderType type,
                                          Long customerId,
                                          LocalDateTime startDate,
                                          LocalDateTime endDate,
                                          Pageable pageable) {
        return orderService.getOrdersWithFilters(status, type, customerId, startDate, endDate, pageable).map(OrderMapper::toDto);
    }

    public Page<OrderDto> searchOrders(String keyword, Pageable pageable) {
        return orderService.searchOrders(keyword, pageable).map(OrderMapper::toDto);
    }

    public Optional<OrderDto> getOrderById(Long id) {
        return orderService.getOrderById(id).map(OrderMapper::toDto);
    }

    public Optional<OrderDto> getOrderByNumber(String orderNumber) {
        return orderService.getOrderByNumber(orderNumber).map(OrderMapper::toDto);
    }

    public List<OrderDto> getOrdersByCustomerId(Long customerId) {
        return orderService.getOrdersByCustomerId(customerId).stream().map(OrderMapper::toDto).toList();
    }

    public Long getOrderCountByStatus(Order.OrderStatus status) {
        return orderService.getOrderCountByStatus(status);
    }
}
