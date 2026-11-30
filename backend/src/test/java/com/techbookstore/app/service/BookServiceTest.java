package com.techbookstore.app.service;

import com.techbookstore.app.dto.*;
import com.techbookstore.app.entity.*;
import com.techbookstore.app.exception.BookNotFoundException;
import com.techbookstore.app.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {
    @Mock private BookRepository books;
    @Mock private PublisherRepository publishers;
    @InjectMocks private BookService service;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void blankKeywordUsesPaginatedListing(String keyword) {
        var pageable = PageRequest.of(2, 5, Sort.by("title").descending());
        when(books.findAll(pageable)).thenReturn(new PageImpl<>(List.of(book(), book()), pageable, 12));
        var result = service.getAllBooks(keyword, pageable);
        assertEquals(pageable, result.getPageable());
        assertEquals(12, result.getTotalElements());
        assertEquals("Java", result.getContent().get(0).getTitle());
        verify(books).findAll(pageable);
        verifyNoMoreInteractions(books);
    }

    @Test
    void nonblankKeywordIsTrimmedWithoutChangingPaginationOrSort() {
        var pageable = PageRequest.of(1, 3, Sort.by("sellingPrice").ascending());
        when(books.findByKeyword("Java", pageable)).thenReturn(new PageImpl<>(List.of(book()), pageable, 4));
        var result = service.getAllBooks(" Java ", pageable);
        assertEquals(4, result.getTotalElements());
        assertEquals(pageable, result.getPageable());
        verify(books).findByKeyword("Java", pageable);
        verifyNoMoreInteractions(books);
    }

    @Test
    void lookupsMapPublisherAndBookFields() {
        var book = book();
        when(books.findById(1L)).thenReturn(Optional.of(book));
        when(books.findByIsbn13(book.getIsbn13())).thenReturn(Optional.of(book));
        assertEquals("Publisher", service.getBookById(1L).getPublisherName());
        assertEquals("Java", service.getBookByIsbn(book.getIsbn13()).getTitle());
    }

    @Test
    void missingBooksKeepDomainExceptionsAndPreventWrites() {
        assertThrows(BookNotFoundException.class, () -> service.getBookById(1L));
        var isbnFailure = assertThrows(BookNotFoundException.class, () -> service.getBookByIsbn("MISSING"));
        assertEquals("Book not found with ISBN: MISSING", isbnFailure.getMessage());
        assertThrows(BookNotFoundException.class, () -> service.updateBook(1L, new UpdateBookRequest()));
        assertThrows(BookNotFoundException.class, () -> service.deleteBook(1L));
        verify(books, never()).save(any());
        verify(books, never()).deleteById(any());
    }

    @Test
    void creationResolvesPublisherAndCopiesEditableFields() {
        var publisher = new Publisher("Resolved");
        publisher.setId(4L);
        when(publishers.findById(4L)).thenReturn(Optional.of(publisher));
        when(books.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var request = request();
        var reference = new CreateBookRequest.PublisherReference();
        reference.setId(4L);
        request.setPublisher(reference);
        var result = service.createBook(request);
        var saved = org.mockito.ArgumentCaptor.forClass(Book.class);
        verify(books).save(saved.capture());
        assertNull(saved.getValue().getId());
        assertSame(publisher, saved.getValue().getPublisher());
        assertFields(result);
        assertEquals("Resolved", result.getPublisherName());
    }

    @Test
    void updateKeepsPathIdAndClearsOptionalFieldsWhenOmitted() {
        var existing = book();
        existing.setLevel(Book.TechLevel.ADVANCED);
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        when(books.save(existing)).thenReturn(existing);
        var request = new UpdateBookRequest();
        request.setIsbn13("9781234567899");
        request.setTitle("Updated");
        var result = service.updateBook(1L, request);
        assertEquals(1L, result.getId());
        assertEquals("Updated", result.getTitle());
        assertEquals("9781234567899", result.getIsbn13());
        assertNull(result.getPublisherName());
        assertNull(result.getLevel());
        verifyNoInteractions(publishers);
    }

    @Test
    void unknownPublisherDoesNotWriteOrMutateExistingBook() {
        var existing = book();
        when(books.findById(1L)).thenReturn(Optional.of(existing));
        var request = new UpdateBookRequest();
        request.setTitle("Changed");
        var reference = new CreateBookRequest.PublisherReference();
        reference.setId(99L);
        request.setPublisher(reference);
        assertThrows(IllegalArgumentException.class, () -> service.createBook(request));
        assertThrows(IllegalArgumentException.class, () -> service.updateBook(1L, request));
        assertEquals("Java", existing.getTitle());
        verify(books, never()).save(any());
    }

    @Test
    void existingBookIsDeletedById() {
        when(books.existsById(1L)).thenReturn(true);
        service.deleteBook(1L);
        verify(books).deleteById(1L);
    }

    private Book book() {
        var book = new Book("9781234567890", "Java");
        book.setId(1L);
        book.setPublisher(new Publisher("Publisher"));
        return book;
    }

    private CreateBookRequest request() {
        var request = new CreateBookRequest();
        request.setIsbn13("9781234567890");
        request.setTitle("Java");
        request.setTitleEn("Java EN");
        request.setPublicationDate(LocalDate.of(2025, 1, 15));
        request.setEdition(2);
        request.setListPrice(new BigDecimal("100.00"));
        request.setSellingPrice(new BigDecimal("90.50"));
        request.setPages(250);
        request.setLevel("INTERMEDIATE");
        request.setVersionInfo("21");
        request.setSampleCodeUrl("https://example.com/code");
        return request;
    }

    private void assertFields(BookDto book) {
        assertEquals("9781234567890", book.getIsbn13());
        assertEquals("Java", book.getTitle());
        assertEquals("Java EN", book.getTitleEn());
        assertEquals(LocalDate.of(2025, 1, 15), book.getPublicationDate());
        assertEquals(2, book.getEdition());
        assertEquals(new BigDecimal("100.00"), book.getListPrice());
        assertEquals(new BigDecimal("90.50"), book.getSellingPrice());
        assertEquals(250, book.getPages());
        assertEquals("INTERMEDIATE", book.getLevel());
        assertEquals("21", book.getVersionInfo());
        assertEquals("https://example.com/code", book.getSampleCodeUrl());
    }
}
