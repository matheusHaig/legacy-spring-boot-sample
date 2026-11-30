package com.techbookstore.app.controller;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.exception.GlobalExceptionHandler;
import com.techbookstore.app.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookControllerTest {
    private BookService books;
    private MockMvc mvc;
    private final String payload = "{\"isbn13\":\"9781234567890\",\"title\":\"Java\"}";

    @BeforeEach
    void setUp() {
        books = mock(BookService.class);
        mvc = MockMvcBuilders.standaloneSetup(new BookController(books))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void paginationSortAndKeywordReachService() throws Exception {
        when(books.getAllBooks(any(), any())).thenReturn(new PageImpl<>(java.util.List.of(), PageRequest.of(0, 10), 0));
        mvc.perform(get("/api/v1/books").param("page","2").param("size","5")
                .param("sortBy","title").param("sortDir","DESC").param("keyword"," Java "))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        verify(books).getAllBooks(" Java ", PageRequest.of(2,5,Sort.by("title").descending()));
    }

    @Test
    void omittedPaginationKeepsExistingDefaults() throws Exception {
        when(books.getAllBooks(isNull(), any())).thenReturn(new PageImpl<>(java.util.List.of(), PageRequest.of(0, 10), 0));
        mvc.perform(get("/api/v1/books")).andExpect(status().isOk());
        verify(books).getAllBooks(null, PageRequest.of(0,10,Sort.by("id").ascending()));
    }

    @ParameterizedTest
    @CsvSource({"sortBy,unknown", "sortBy,publisher.name", "sortDir,invalid"})
    void invalidSortNeverCallsService(String parameter, String value) throws Exception {
        mvc.perform(get("/api/v1/books").param(parameter,value)).andExpect(status().isBadRequest());
        verifyNoInteractions(books);
    }

    @Test
    void lookupsKeepRoutesAndDtoResponses() throws Exception {
        var book = dto();
        when(books.getBookById(1L)).thenReturn(book);
        when(books.getBookByIsbn("9781234567890")).thenReturn(book);
        for (var path : new String[]{"/api/v1/books/1","/api/v1/books/isbn/9781234567890"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Java"));
        }
    }

    @Test
    void createAndUpdateKeepSuccessCodesAndPathId() throws Exception {
        when(books.createBook(any())).thenReturn(dto());
        when(books.updateBook(eq(1L),any())).thenReturn(dto());
        mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        mvc.perform(put("/api/v1/books/1").contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Java"));
        var request = org.mockito.ArgumentCaptor.forClass(UpdateBookRequest.class);
        verify(books).updateBook(eq(1L),request.capture());
        assertEquals("Java", request.getValue().getTitle());
    }

    @Test
    void deleteKeepsNoContentResponse() throws Exception {
        mvc.perform(delete("/api/v1/books/1")).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(books).deleteBook(1L);
    }

    @Test
    void invalidCreateAndUpdateAreRejectedBeforeService() throws Exception {
        mvc.perform(post("/api/v1/books").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/books/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(books);
    }

    private BookDto dto() {
        var book = new BookDto();
        book.setId(1L);
        book.setTitle("Java");
        return book;
    }
}
