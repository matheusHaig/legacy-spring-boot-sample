package com.techbookstore.app.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.techbookstore.app.config.DataInitializer;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.entity.Publisher;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.PublisherRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.cache.type=simple")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser
@Transactional
class BookInputAndSortIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private BookRepository bookRepository;
    @Autowired private PublisherRepository publisherRepository;
    @Autowired private EntityManager entityManager;
    @MockBean private DataInitializer dataInitializer;

    @Test
    void shouldCreateBookWithoutAcceptingItsIdOrPublisherDetails() throws Exception {
        Book existing = bookRepository.saveAndFlush(new Book("9781234567891", "Existing"));
        Publisher publisher = publisherRepository.saveAndFlush(new Publisher("Original publisher"));
        ObjectNode body = validBook();
        body.put("id", existing.getId());
        body.putObject("publisher").put("id", publisher.getId()).put("name", "Injected name");

        String response = mockMvc.perform(post("/api/v1/books").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.publisherName").value("Original publisher"))
            .andReturn().getResponse().getContentAsString();

        long createdId = objectMapper.readTree(response).get("id").asLong();
        assertNotEquals(existing.getId(), createdId);
        entityManager.flush();
        entityManager.clear();
        assertEquals("Existing", bookRepository.findById(existing.getId()).orElseThrow().getTitle());
        assertEquals("Original publisher", publisherRepository.findById(publisher.getId()).orElseThrow().getName());
        assertEditableFields(bookRepository.findById(createdId).orElseThrow());
    }

    @Test
    void shouldUpdateOnlyTheBookIdentifiedByThePath() throws Exception {
        Book existing = bookRepository.saveAndFlush(new Book("9781234567891", "Existing"));
        Book other = bookRepository.saveAndFlush(new Book("9781234567892", "Other"));
        ObjectNode body = validBook();
        body.put("id", other.getId());

        mockMvc.perform(put("/api/v1/books/{id}", existing.getId()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(existing.getId()));

        entityManager.flush();
        entityManager.clear();
        assertEditableFields(bookRepository.findById(existing.getId()).orElseThrow());
        assertEquals("Other", bookRepository.findById(other.getId()).orElseThrow().getTitle());
    }

    @ParameterizedTest
    @CsvSource({
        "isbn13, bad", "title, ' '", "listPrice, -1", "sellingPrice, 1.001",
        "sellingPrice, 100000000", "pages, 0", "edition, -1", "level, UNKNOWN"
    })
    void shouldValidateBothCreateAndUpdate(String field, String value) throws Exception {
        Book existing = bookRepository.saveAndFlush(new Book("9781234567891", "Existing"));
        ObjectNode body = validBook();
        body.put(field, value);

        for (HttpMethod method : new HttpMethod[]{HttpMethod.POST, HttpMethod.PUT}) {
            String path = method == HttpMethod.POST ? "/api/v1/books" : "/api/v1/books/" + existing.getId();
            mockMvc.perform(request(method, path).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors." + field).exists());
        }
        entityManager.flush();
        entityManager.clear();
        assertEquals(1, bookRepository.count());
        assertEquals("Existing", bookRepository.findById(existing.getId()).orElseThrow().getTitle());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"id\":0}", "{\"id\":999999}"})
    void shouldRejectInvalidPublisherWithoutPersistingBook(String publisher) throws Exception {
        ObjectNode body = validBook();
        body.set("publisher", objectMapper.readTree(publisher));

        mockMvc.perform(post("/api/v1/books").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body.toString()))
            .andExpect(status().isBadRequest());
        assertEquals(0, bookRepository.count());
    }

    @Test
    void shouldRequireIsbnAndTitle() throws Exception {
        mockMvc.perform(post("/api/v1/books").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.isbn13").exists())
            .andExpect(jsonPath("$.fieldErrors.title").exists());
        assertEquals(0, bookRepository.count());
    }

    @ParameterizedTest
    @CsvSource({
        "books, sortBy, unknown", "books, sortBy, publisher.name", "books, sortDir, invalid",
        "customers, sort, unknown", "customers, sort, 'name,invalid'",
        "customers, sort, ','", "customers, sort, 'name,'", "customers, sort, 'name,asc,extra'",
        "orders, sortBy, unknown", "orders, sortBy, orderItems.book.title", "orders, sortDir, invalid"
    })
    void shouldRejectInvalidSortBeforeExecutingQueries(String resource, String parameter, String value) throws Exception {
        mockMvc.perform(get("/api/v1/" + resource).param(parameter, value))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }

    @ParameterizedTest
    @CsvSource({
        "books, sortBy, title, DESC",
        "customers, sort, 'name,desc',",
        "orders, sortBy, totalAmount, asc"
    })
    void shouldAcceptAllowedSortWithAndWithoutKeyword(
            String resource, String fieldParameter, String field, String direction) throws Exception {
        for (String keyword : new String[]{"", "Java"}) {
            var request = get("/api/v1/" + resource).param(fieldParameter, field).param("keyword", keyword);
            if (direction != null) {
                request.param("sortDir", direction);
            }
            mockMvc.perform(request).andExpect(status().isOk());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"books", "customers", "orders"})
    void shouldPreserveDefaultSort(String resource) throws Exception {
        mockMvc.perform(get("/api/v1/" + resource)).andExpect(status().isOk());
    }

    private ObjectNode validBook() {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("isbn13", "9781234567890");
        body.put("title", "Java");
        body.put("titleEn", "Java in English");
        body.put("publicationDate", "2025-01-15");
        body.put("edition", 2);
        body.put("listPrice", new BigDecimal("100.00"));
        body.put("sellingPrice", new BigDecimal("90.50"));
        body.put("pages", 250);
        body.put("level", "INTERMEDIATE");
        body.put("versionInfo", "21");
        body.put("sampleCodeUrl", "https://example.com/code");
        return body;
    }

    private void assertEditableFields(Book book) {
        assertAll(
            () -> assertEquals("9781234567890", book.getIsbn13()),
            () -> assertEquals("Java", book.getTitle()),
            () -> assertEquals("Java in English", book.getTitleEn()),
            () -> assertEquals(LocalDate.of(2025, 1, 15), book.getPublicationDate()),
            () -> assertEquals(2, book.getEdition()),
            () -> assertEquals(new BigDecimal("100.00"), book.getListPrice()),
            () -> assertEquals(new BigDecimal("90.50"), book.getSellingPrice()),
            () -> assertEquals(250, book.getPages()),
            () -> assertEquals(Book.TechLevel.INTERMEDIATE, book.getLevel()),
            () -> assertEquals("21", book.getVersionInfo()),
            () -> assertEquals("https://example.com/code", book.getSampleCodeUrl())
        );
    }
}
