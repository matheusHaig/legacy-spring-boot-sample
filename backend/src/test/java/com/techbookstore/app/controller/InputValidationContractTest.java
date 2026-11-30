package com.techbookstore.app.controller;

import com.techbookstore.app.config.SecurityConfig;
import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.Customer;
import com.techbookstore.app.entity.Order;
import com.techbookstore.app.exception.GlobalExceptionHandler;
import com.techbookstore.app.service.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {OrderController.class, CustomerController.class, BookController.class,
    SalesReportController.class, CustomReportController.class, TechTrendController.class, InventoryController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class, InputValidationContractTest.NativeValidationController.class})
@ActiveProfiles("test")
@WithMockUser
class InputValidationContractTest {
    @Autowired private MockMvc mvc;
    @Autowired private OrderController orderController;
    @Autowired private CustomerController customerController;
    @MockBean private OrderResponseService orders;
    @MockBean private CustomerService customers;
    @MockBean private BookService books;
    @MockBean private SalesReportService salesReports;
    @MockBean private DashboardReportService dashboardReports;
    @MockBean private SalesAnalyticsService salesAnalytics;
    @MockBean private TechTrendReportService techReports;
    @MockBean private EnhancedSalesReportService enhancedSalesReports;
    @MockBean private CustomReportService customReports;
    @MockBean private ReportTemplateService templates;
    @MockBean private ReportDrillDownService drillDown;
    @MockBean private ReportExportService exports;
    @MockBean private TechTrendAnalysisService trends;
    @MockBean private AdvancedInventoryService inventory;

    @Test
    void parameterValidationUsesRealSpringProxies() {
        assertThat(AopUtils.isAopProxy(orderController)).isTrue();
        assertThat(AopUtils.isAopProxy(customerController)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "/api/v1/orders,page,-1", "/api/v1/orders,size,0", "/api/v1/orders,size,-1",
        "/api/v1/customers,page,-1", "/api/v1/customers,size,0",
        "/api/v1/customers/search,keyword,' '", "/api/v1/customers/search,keyword,''",
        "/api/v1/reports/sales/ranking,limit,0", "/api/v1/reports/sales/ranking,limit,101",
        "/api/v1/tech-trends,days,0", "/api/v1/tech-trends,days,366"
    })
    void invalidQueryConstraintsRejectBeforeService(String path, String parameter, String value) throws Exception {
        badRequest(get(path).param(parameter, value), "VALIDATION_ERROR");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/orders/0", "/api/v1/orders/-1", "/api/v1/orders/customer/-1",
        "/api/v1/orders/number/ ", "/api/v1/customers/0", "/api/v1/customers/-1",
        "/api/v1/customers/-1/orders"})
    void invalidIdentifiersRejectBeforeService(String path) throws Exception {
        badRequest(get(path), "VALIDATION_ERROR");
    }

    @ParameterizedTest
    @CsvSource({
        "POST,/api/v1/orders/-1/confirm", "POST,/api/v1/orders/-1/pick",
        "POST,/api/v1/orders/-1/ship", "POST,/api/v1/orders/-1/deliver",
        "DELETE,/api/v1/customers/-1"
    })
    void invalidMutationIdentifiersRejectBeforeService(String method, String path) throws Exception {
        badRequest((method.equals("DELETE") ? delete(path) : post(path)).with(csrf()), "VALIDATION_ERROR");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "[null]", "[{}]", "[{\"quantity\":1}]",
        "[{\"bookId\":1}]", "[{\"bookId\":1,\"quantity\":null}]",
        "[{\"bookId\":1,\"quantity\":0}]", "[{\"bookId\":1,\"quantity\":-1}]"})
    void invalidOrderItemsRejectBeforeService(String items) throws Exception {
        var result = badRequest(post("/api/v1/orders").with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(orderBody(items)), "VALIDATION_ERROR");
        assertThat(result.getResolvedException()).isInstanceOf(MethodArgumentNotValidException.class);
    }

    @Test
    void cascadeErrorsIdentifyTheInvalidItemField() throws Exception {
        mvc.perform(post("/api/v1/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(orderBody("[{\"bookId\":1,\"quantity\":0}]")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors['orderItems[0].quantity']").exists());
        noServiceCalls();
    }

    @ParameterizedTest
    @CsvSource({
        "POST,/api/v1/orders,{}", "POST,/api/v1/customers,{}", "PUT,/api/v1/customers/1,{}",
        "POST,/api/v1/books,{}", "PUT,/api/v1/books/1,{}",
        "POST,/api/v1/inventory/sell,{}", "POST,/api/v1/reports/custom-reports,{}",
        "POST,/api/v1/customers,'{\"customerType\":\"OTHER\",\"name\":\"A\",\"email\":\"bad\",\"phone\":\"1\"}'",
        "POST,/api/v1/inventory/sell,'{\"bookId\":1,\"quantity\":0}'"
    })
    void existingConstrainedBodiesRemainValidated(String method, String path, String body) throws Exception {
        badRequest((method.equals("PUT") ? put(path) : post(path)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(body), "VALIDATION_ERROR");
    }

    @ParameterizedTest
    @CsvSource({"/api/v1/orders/abc", "/api/v1/orders/null", "/api/v1/customers/abc"})
    void malformedIdentifiersRejectBeforeService(String path) throws Exception {
        badRequest(get(path), "INVALID_ARGUMENT");
    }

    @Test
    void missingRequiredParameterAndUnreadableBodiesKeepStandardErrors() throws Exception {
        badRequest(get("/api/v1/customers/search"), "MISSING_PARAMETER");
        badRequest(post("/api/v1/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{"), "INVALID_REQUEST");
        badRequest(post("/api/v1/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(orderBody("[{\"bookId\":1,\"quantity\":\"bad\"}]")), "INVALID_REQUEST");
        badRequest(post("/api/v1/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("null"), "INVALID_REQUEST");
    }

    @Test
    void validOrderStillMapsItemsAndReturnsExistingResponse() throws Exception {
        OrderDto response = new OrderDto();
        response.setId(42L);
        when(orders.createOrder(any())).thenReturn(response);
        mvc.perform(post("/api/v1/orders").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(orderBody("[{\"bookId\":7,\"quantity\":2}]")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(42));
        ArgumentCaptor<Order> order = ArgumentCaptor.forClass(Order.class);
        verify(orders).createOrder(order.capture());
        assertThat(order.getValue().getCustomerId()).isEqualTo(1L);
        assertThat(order.getValue().getOrderItems()).singleElement().satisfies(item -> {
            assertThat(item.getBook().getId()).isEqualTo(7L);
            assertThat(item.getQuantity()).isEqualTo(2);
        });
    }

    @Test
    void validQueriesKeepExistingDefaultsAndIdentifiers() throws Exception {
        when(orders.getOrdersWithFilters(any(), any(), any(), any(), any(), any())).thenReturn(Page.empty());
        when(customers.getAllCustomers(any())).thenReturn(Page.empty());
        mvc.perform(get("/api/v1/orders")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/customers")).andExpect(status().isOk());
        var orderPage = ArgumentCaptor.forClass(Pageable.class);
        verify(orders).getOrdersWithFilters(isNull(), isNull(), isNull(), isNull(), isNull(), orderPage.capture());
        assertThat(orderPage.getValue().getPageNumber()).isZero();
        assertThat(orderPage.getValue().getPageSize()).isEqualTo(10);
        var customerPage = ArgumentCaptor.forClass(Pageable.class);
        verify(customers).getAllCustomers(customerPage.capture());
        assertThat(customerPage.getValue().getPageSize()).isEqualTo(20);
        Customer customer = new Customer();
        customer.setId(1L);
        when(customers.getCustomerById(1L)).thenReturn(customer);
        mvc.perform(get("/api/v1/customers/1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1));
        verify(customers).getCustomerById(1L);
    }

    @Test
    void nativeSpringMethodValidationUsesTheStandardErrorContract() throws Exception {
        var result = badRequest(get("/test/native-validation").param("id", "0"), "VALIDATION_ERROR");
        assertThat(result.getResolvedException()).isInstanceOf(HandlerMethodValidationException.class);
        badRequest(get("/test/native-validation"), "VALIDATION_ERROR");
    }

    @Test
    void returnValueValidationRemainsAServerError() throws Exception {
        mvc.perform(get("/test/native-validation/return"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    private org.springframework.test.web.servlet.MvcResult badRequest(
            MockHttpServletRequestBuilder request, String code) throws Exception {
        var result = mvc.perform(request).andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value(code))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.timestamp").exists()).andReturn();
        if (code.equals("VALIDATION_ERROR")) {
            assertThat(result.getResponse().getContentAsString()).contains("fieldErrors");
        }
        noServiceCalls();
        return result;
    }

    private void noServiceCalls() {
        verifyNoInteractions(orders, customers, books, salesReports, dashboardReports, salesAnalytics,
            techReports, enhancedSalesReports, customReports, templates, drillDown, exports, trends, inventory);
    }

    private String orderBody(String items) {
        return "{\"customerId\":1,\"type\":\"ONLINE\",\"paymentMethod\":\"CASH\",\"orderItems\":" + items + "}";
    }

    @RestController
    static class NativeValidationController {
        @GetMapping("/test/native-validation")
        public long validate(@RequestParam(required = false) @NotNull @Min(1) Long id) {
            return id;
        }

        @GetMapping("/test/native-validation/return")
        @Positive
        public int invalidReturnValue() {
            return 0;
        }
    }
}
