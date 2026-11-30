package com.techbookstore.app.integration;

import com.techbookstore.app.config.DataInitializer;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.jpa.open-in-view=false", "spring.cache.type=simple",
    "spring.datasource.url=jdbc:h2:mem:dto-contract;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderDtoSerializationIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private TransactionTemplate transactions;
    @Autowired private BookRepository books;
    @Autowired private OrderRepository orders;
    @MockBean private DataInitializer initializer;

    @Test
    void orderItemsAreMappedInsideTransactionWithoutOpenSessionInView() throws Exception {
        Long id = transactions.execute(status -> {
            Book book = books.save(new Book("9781234567833", "Lazy Java"));
            Order order = new Order(Order.OrderType.ONLINE, Order.PaymentMethod.CASH);
            order.setOrderNumber("DTO-LAZY");
            order.setCustomerId(1L);
            order.getOrderItems().add(new OrderItem(order, book, 2, BigDecimal.TEN));
            return orders.saveAndFlush(order).getId();
        });

        mvc.perform(get("/api/v1/orders/{id}", id).with(user("tester")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orderItems[0].bookTitle").value("Lazy Java"))
            .andExpect(jsonPath("$.orderItems[0].quantity").value(2))
            .andExpect(jsonPath("$.orderItems[0].book").doesNotExist());
    }
}
