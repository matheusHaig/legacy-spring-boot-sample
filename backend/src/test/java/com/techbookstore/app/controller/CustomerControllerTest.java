package com.techbookstore.app.controller;

import com.techbookstore.app.entity.Customer;
import com.techbookstore.app.exception.GlobalExceptionHandler;
import com.techbookstore.app.service.CustomerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CustomerControllerTest {
    private CustomerService customers;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        customers = mock(CustomerService.class);
        mvc = MockMvcBuilders.standaloneSetup(new CustomerController(customers))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @ParameterizedTest
    @CsvSource({"7,3,2,12", "0,0,0,0"})
    void statsSumAllStatusesAndKeepActiveSeparate(long active, long inactive, long deleted, long total) throws Exception {
        when(customers.getCustomerCountByStatus(Customer.CustomerStatus.ACTIVE)).thenReturn(active);
        when(customers.getCustomerCountByStatus(Customer.CustomerStatus.INACTIVE)).thenReturn(inactive);
        when(customers.getCustomerCountByStatus(Customer.CustomerStatus.DELETED)).thenReturn(deleted);
        mvc.perform(get("/api/v1/customers/stats"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalCustomers").value(total))
            .andExpect(jsonPath("$.activeCustomers").value(active))
            .andExpect(jsonPath("$.inactiveCustomers").value(inactive))
            .andExpect(jsonPath("$.deletedCustomers").value(deleted));
        for (var customerStatus : Customer.CustomerStatus.values()) {
            verify(customers).getCustomerCountByStatus(customerStatus);
        }
        verifyNoMoreInteractions(customers);
    }

    @ParameterizedTest
    @CsvSource({
        "sort,'unknown,asc'", "sort,'name,sideways'", "sort,'name,asc,extra'",
        "sort,','", "sort,',asc'", "sort,'name,'",
        "customerType,INVALID", "status,INVALID"
    })
    void invalidSortAndEnumsReturnBadRequest(String parameter, String value) throws Exception {
        mvc.perform(get("/api/v1/customers").param(parameter, value))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
        verifyNoInteractions(customers);
    }
}
