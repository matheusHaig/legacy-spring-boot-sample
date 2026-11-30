package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.OrderDto;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.Order;
import com.techbookstore.app.exception.OrderNotFoundException;
import com.techbookstore.app.entity.OrderItem;
import com.techbookstore.app.service.OrderResponseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * REST controller for order management operations.
 */
@RestController
@Validated
@RequestMapping("/api/v1/orders")
public class OrderController {

    private static final Set<String> SORT_FIELDS = Set.of(
        "id", "orderNumber", "customerId", "status", "type", "paymentMethod", "totalAmount",
        "orderDate", "confirmedDate", "shippedDate", "deliveredDate", "createdAt", "updatedAt");
    
    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);
    
    private final OrderResponseService orderService;
    
    /**
     * Constructor injection for dependencies.
     */
    public OrderController(OrderResponseService orderService) {
        this.orderService = orderService;
    }
    
    /**
     * Creates a new order.
     * 
     * @param request the order creation request
     * @return the created order
     */
    @PostMapping
    public ResponseEntity<OrderDto> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        logger.info("Creating new order for customer: {}", request.getCustomerId());
        
        Order order = new Order(Order.OrderType.valueOf(request.getType()), Order.PaymentMethod.valueOf(request.getPaymentMethod()));
        order.setCustomerId(request.getCustomerId());
        order.setNotes(request.getNotes());
        
        // Convert request items to OrderItems
        for (CreateOrderRequest.OrderItemRequest itemRequest : request.getOrderItems()) {
            OrderItem orderItem = new OrderItem();
            Book book = new Book();
            book.setId(itemRequest.getBookId());
            orderItem.setBook(book);
            orderItem.setQuantity(itemRequest.getQuantity());
            orderItem.setOrder(order);
            order.getOrderItems().add(orderItem);
        }
        
        OrderDto savedOrder = orderService.createOrder(order);
        return ResponseEntity.ok(savedOrder);
    }
    
    /**
     * Retrieves orders with optional filtering and pagination.
     * 
     * @param page page number (0-based)
     * @param size page size
     * @param sortBy field to sort by
     * @param sortDir sort direction (asc/desc)
     * @param status filter by order status
     * @param type filter by order type
     * @param customerId filter by customer ID
     * @param startDate filter by start date
     * @param endDate filter by end date
     * @param keyword search keyword
     * @return page of orders
     */
    @GetMapping
    public ResponseEntity<Page<OrderDto>> getAllOrders(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) int size,
            @RequestParam(defaultValue = "orderDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) String keyword) {
        
        logger.debug("Fetching orders - page: {}, size: {}, keyword: {}", page, size, keyword);
        
        Sort sort = SortValidation.by(sortBy, sortDir, SORT_FIELDS);
        
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<OrderDto> orders;
        if (keyword != null && !keyword.trim().isEmpty()) {
            orders = orderService.searchOrders(keyword.trim(), pageable);
        } else {
            Order.OrderStatus orderStatus = status != null ? Order.OrderStatus.valueOf(status) : null;
            Order.OrderType orderType = type != null ? Order.OrderType.valueOf(type) : null;
            orders = orderService.getOrdersWithFilters(orderStatus, orderType, customerId, startDate, endDate, pageable);
        }
        
        Page<OrderDto> orderDtos = orders;
        return ResponseEntity.ok(orderDtos);
    }
    
    /**
     * Retrieves a specific order by ID.
     * 
     * @param id the order ID
     * @return the order if found
     */
    @GetMapping("/{id}")
    public ResponseEntity<OrderDto> getOrderById(@PathVariable @Positive Long id) {
        logger.debug("Fetching order with ID: {}", id);
        
        Optional<OrderDto> order = orderService.getOrderById(id);
        if (order.isPresent()) {
            return ResponseEntity.ok(order.get());
        } else {
            throw new OrderNotFoundException(id);
        }
    }
    
    /**
     * Retrieves a specific order by order number.
     * 
     * @param orderNumber the order number
     * @return the order if found
     */
    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<OrderDto> getOrderByNumber(@PathVariable @NotBlank String orderNumber) {
        logger.debug("Fetching order with number: {}", orderNumber);
        
        Optional<OrderDto> order = orderService.getOrderByNumber(orderNumber);
        if (order.isPresent()) {
            return ResponseEntity.ok(order.get());
        } else {
            throw new OrderNotFoundException("Order not found with number: " + orderNumber);
        }
    }
    
    /**
     * Retrieves all orders for a specific customer.
     * 
     * @param customerId the customer ID
     * @return list of orders for the customer
     */
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<OrderDto>> getOrdersByCustomerId(@PathVariable @Positive Long customerId) {
        logger.debug("Fetching orders for customer: {}", customerId);
        
        List<OrderDto> orders = orderService.getOrdersByCustomerId(customerId);
        List<OrderDto> orderDtos = orders;
        return ResponseEntity.ok(orderDtos);
    }
    
    /**
     * Confirms an order and reserves inventory.
     * 
     * @param id the order ID
     * @return the confirmed order
     */
    @PostMapping("/{id}/confirm")
    public ResponseEntity<OrderDto> confirmOrder(@PathVariable @Positive Long id) {
        logger.info("Confirming order: {}", id);
        
        OrderDto order = orderService.confirmOrder(id);
        return ResponseEntity.ok(order);
    }
    
    /**
     * Marks an order as being picked.
     * 
     * @param id the order ID
     * @return the updated order
     */
    @PostMapping("/{id}/pick")
    public ResponseEntity<OrderDto> pickOrder(@PathVariable @Positive Long id) {
        logger.info("Marking order {} as picking", id);
        
        OrderDto order = orderService.updateOrderStatus(id, Order.OrderStatus.PICKING);
        return ResponseEntity.ok(order);
    }
    
    /**
     * Marks an order as shipped.
     * 
     * @param id the order ID
     * @return the updated order
     */
    @PostMapping("/{id}/ship")
    public ResponseEntity<OrderDto> shipOrder(@PathVariable @Positive Long id) {
        logger.info("Marking order {} as shipped", id);
        
        OrderDto order = orderService.updateOrderStatus(id, Order.OrderStatus.SHIPPED);
        return ResponseEntity.ok(order);
    }
    
    /**
     * Marks an order as delivered.
     * 
     * @param id the order ID
     * @return the updated order
     */
    @PostMapping("/{id}/deliver")
    public ResponseEntity<OrderDto> deliverOrder(@PathVariable @Positive Long id) {
        logger.info("Marking order {} as delivered", id);
        
        OrderDto order = orderService.updateOrderStatus(id, Order.OrderStatus.DELIVERED);
        return ResponseEntity.ok(order);
    }
    
    /**
     * Retrieves order status counts for dashboard.
     * 
     * @return status count statistics
     */
    @GetMapping("/stats/status-count")
    public ResponseEntity<StatusCountResponse> getOrderStatusCounts() {
        logger.debug("Fetching order status counts");
        
        StatusCountResponse response = new StatusCountResponse();
        response.setPending(orderService.getOrderCountByStatus(Order.OrderStatus.PENDING));
        response.setConfirmed(orderService.getOrderCountByStatus(Order.OrderStatus.CONFIRMED));
        response.setPicking(orderService.getOrderCountByStatus(Order.OrderStatus.PICKING));
        response.setShipped(orderService.getOrderCountByStatus(Order.OrderStatus.SHIPPED));
        response.setDelivered(orderService.getOrderCountByStatus(Order.OrderStatus.DELIVERED));
        response.setCancelled(orderService.getOrderCountByStatus(Order.OrderStatus.CANCELLED));
        return ResponseEntity.ok(response);
    }
    
    // Request DTOs
    
    /**
     * Request DTO for creating orders.
     */
    
    /**
     * Response DTO for order status counts.
     */
        
}
