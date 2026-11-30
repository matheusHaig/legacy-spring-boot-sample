package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.CustomerDto;
import com.techbookstore.app.dto.OrderDto;
import com.techbookstore.app.entity.Customer;
import com.techbookstore.app.entity.Order;
import com.techbookstore.app.service.CustomerService;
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
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

/**
 * REST controller for customer management operations.
 */
@RestController
@Validated
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private static final Set<String> SORT_FIELDS = Set.of(
        "id", "name", "nameKana", "email", "phone", "customerType", "status",
        "birthDate", "gender", "occupation", "companyName", "department", "postalCode",
        "createdAt", "updatedAt");
    
    private static final Logger logger = LoggerFactory.getLogger(CustomerController.class);
    
    private final CustomerService customerService;
    
    /**
     * Constructor injection for dependencies.
     */
    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }
    
    /**
     * Creates a new customer.
     * 
     * @param request the customer creation request
     * @return the created customer
     */
    @PostMapping
    public ResponseEntity<CustomerDto> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        logger.info("Creating new customer with email: {}", request.getEmail());
        
        Customer customer = mapRequestToCustomer(request);
        Customer savedCustomer = customerService.createCustomer(customer);
        return ResponseEntity.ok(CustomerMapper.toDto(savedCustomer));
    }
    
    /**
     * Updates an existing customer.
     * 
     * @param id the customer ID
     * @param request the customer update request
     * @return the updated customer
     */
    @PutMapping("/{id}")
    public ResponseEntity<CustomerDto> updateCustomer(@PathVariable @Positive Long id, 
                                                     @Valid @RequestBody UpdateCustomerRequest request) {
        logger.info("Updating customer with ID: {}", id);
        
        Customer customer = mapRequestToCustomer(request);
        Customer updatedCustomer = customerService.updateCustomer(id, customer);
        return ResponseEntity.ok(CustomerMapper.toDto(updatedCustomer));
    }
    
    /**
     * Retrieves customers with optional filtering and pagination.
     * 
     * @param page page number (0-based)
     * @param size page size
     * @param sort sort parameter (e.g., "name,asc")
     * @param keyword search keyword
     * @param customerType customer type filter
     * @param status customer status filter
     * @param startDate start date filter
     * @param endDate end date filter
     * @return page of customers
     */
    @GetMapping
    public ResponseEntity<Page<CustomerDto>> getCustomers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size,
            @RequestParam(defaultValue = "name,asc") String sort,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String customerType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        String[] sortParams = sort.split(",", -1);
        if (sortParams.length > 2) {
            throw new IllegalArgumentException("Sort must use field or field,direction");
        }
        Sort validatedSort = SortValidation.by(
            sortParams[0], sortParams.length == 2 ? sortParams[1] : "asc", SORT_FIELDS);
        Pageable pageable = PageRequest.of(page, size, validatedSort);
        
        Page<Customer> customers;
        
        if (keyword != null && !keyword.trim().isEmpty()) {
            logger.debug("Searching customers with keyword: {}", keyword);
            customers = customerService.searchCustomers(keyword.trim(), pageable);
        } else if (customerType != null || status != null || startDate != null || endDate != null) {
            logger.debug("Filtering customers with type: {}, status: {}, startDate: {}, endDate: {}", 
                    customerType, status, startDate, endDate);
            Customer.CustomerType typeFilter = customerType != null ? Customer.CustomerType.valueOf(customerType) : null;
            Customer.CustomerStatus statusFilter = status != null ? Customer.CustomerStatus.valueOf(status) : null;
            customers = customerService.findCustomersWithFilters(typeFilter, statusFilter, startDate, endDate, pageable);
        } else {
            logger.debug("Fetching all customers with page: {}, size: {}", page, size);
            customers = customerService.getAllCustomers(pageable);
        }
        
        Page<CustomerDto> customerDtos = customers.map(CustomerMapper::toDto);
        return ResponseEntity.ok(customerDtos);
    }
    
    /**
     * Retrieves a specific customer by ID.
     * 
     * @param id the customer ID
     * @return the customer
     */
    @GetMapping("/{id}")
    public ResponseEntity<CustomerDto> getCustomer(@PathVariable @Positive Long id) {
        logger.debug("Fetching customer with ID: {}", id);
        
        Customer customer = customerService.getCustomerById(id);
        return ResponseEntity.ok(CustomerMapper.toDto(customer));
    }
    
    /**
     * Deletes a customer (logical delete).
     * 
     * @param id the customer ID
     * @return success response
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteCustomer(@PathVariable @Positive Long id) {
        logger.info("Deleting customer with ID: {}", id);
        
        customerService.deleteCustomer(id);
        Map<String, String> response = new HashMap<>();
        response.put("message", "Customer deleted successfully");
        return ResponseEntity.ok(response);
    }
    
    /**
     * Retrieves all orders for a specific customer.
     * 
     * @param id the customer ID
     * @return list of orders for the customer
     */
    @GetMapping("/{id}/orders")
    public ResponseEntity<List<OrderDto>> getCustomerOrders(@PathVariable @Positive Long id) {
        logger.debug("Fetching orders for customer: {}", id);
        
        List<Order> orders = customerService.getCustomerOrders(id);
        List<OrderDto> orderDtos = orders.stream()
                .map(OrderMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(orderDtos);
    }
    
    /**
     * Advanced customer search endpoint.
     * 
     * @param keyword search keyword
     * @param page page number
     * @param size page size
     * @return search results
     */
    @GetMapping("/search")
    public ResponseEntity<Page<CustomerDto>> searchCustomers(
            @RequestParam @NotBlank String keyword,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {
        
        logger.debug("Advanced search for customers with keyword: {}", keyword);
        
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        Page<Customer> customers = customerService.searchCustomers(keyword, pageable);
        Page<CustomerDto> customerDtos = customers.map(CustomerMapper::toDto);
        
        return ResponseEntity.ok(customerDtos);
    }
    
    /**
     * Gets customer statistics.
     * 
     * @return customer statistics
     */
    @GetMapping("/stats")
    public ResponseEntity<CustomerPayloads.CustomerStatsStats> getCustomerStats() {
        logger.debug("Fetching customer statistics");

        Long activeCustomers = customerService.getCustomerCountByStatus(
                Customer.CustomerStatus.ACTIVE);

        Long inactiveCustomers = customerService.getCustomerCountByStatus(
                Customer.CustomerStatus.INACTIVE);

        Long deletedCustomers = customerService.getCustomerCountByStatus(
                Customer.CustomerStatus.DELETED);

        Long totalCustomers = activeCustomers
                + inactiveCustomers
                + deletedCustomers;

        CustomerPayloads.CustomerStatsStats stats = new CustomerPayloads.CustomerStatsStats();
        stats.totalCustomers = totalCustomers;
        stats.inactiveCustomers = inactiveCustomers;
        stats.deletedCustomers = deletedCustomers;
        stats.activeCustomers = activeCustomers;

        return ResponseEntity.ok(stats);
    }
    
    /**
     * Maps a customer request DTO to a Customer entity with proper exception handling.
     * 
     * @param request the customer request
     * @return the mapped customer entity
     */
    private Customer mapRequestToCustomer(CreateCustomerRequest request) {
        Customer customer = new Customer();
        
        try {
            customer.setCustomerType(Customer.CustomerType.valueOf(request.getCustomerType()));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid customer type: " + request.getCustomerType());
        }
        
        customer.setName(request.getName());
        customer.setNameKana(request.getNameKana());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setBirthDate(request.getBirthDate());
        
        if (request.getGender() != null && !request.getGender().trim().isEmpty()) {
            try {
                customer.setGender(Customer.Gender.valueOf(request.getGender()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid gender: " + request.getGender());
            }
        }
        
        customer.setOccupation(request.getOccupation());
        customer.setCompanyName(request.getCompanyName());
        customer.setDepartment(request.getDepartment());
        customer.setPostalCode(request.getPostalCode());
        customer.setAddress(request.getAddress());
        customer.setNotes(request.getNotes());
        
        return customer;
    }
    
    /**
     * Request DTO for creating customers.
     */
    
    /**
     * Request DTO for updating customers.
     */
    public static class UpdateCustomerRequest extends CreateCustomerRequest {
        // Inherits all fields from CreateCustomerRequest
    }
}
