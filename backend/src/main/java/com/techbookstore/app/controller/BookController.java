package com.techbookstore.app.controller;

import com.techbookstore.app.mapper.*;
import com.techbookstore.app.dto.BookDto;
import com.techbookstore.app.dto.CreateBookRequest;
import com.techbookstore.app.dto.UpdateBookRequest;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.exception.BookNotFoundException;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.PublisherRepository;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private static final Set<String> SORT_FIELDS = Set.of(
        "id", "isbn13", "title", "titleEn", "publicationDate", "edition",
        "listPrice", "sellingPrice", "pages", "level", "versionInfo", "sampleCodeUrl");

    private final BookRepository bookRepository;
    private final PublisherRepository publisherRepository;

    public BookController(BookRepository bookRepository, PublisherRepository publisherRepository) {
        this.bookRepository = bookRepository;
        this.publisherRepository = publisherRepository;
    }

    @GetMapping
    public ResponseEntity<Page<BookDto>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword) {

        Sort sort = SortValidation.by(sortBy, sortDir, SORT_FIELDS);
        
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Book> books;
        if (keyword != null && !keyword.trim().isEmpty()) {
            books = bookRepository.findByKeyword(keyword.trim(), pageable);
        } else {
            books = bookRepository.findAll(pageable);
        }
        
        Page<BookDto> bookDtos = books.map(BookMapper::toDto);
        return ResponseEntity.ok(bookDtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookDto> getBookById(@PathVariable Long id) {
        Optional<Book> book = bookRepository.findById(id);
        if (book.isPresent()) {
            return ResponseEntity.ok(BookMapper.toDto(book.get()));
        } else {
            throw new BookNotFoundException(id);
        }
    }

    @GetMapping("/isbn/{isbn13}")
    public ResponseEntity<BookDto> getBookByIsbn(@PathVariable String isbn13) {
        Optional<Book> book = bookRepository.findByIsbn13(isbn13);
        if (book.isPresent()) {
            return ResponseEntity.ok(BookMapper.toDto(book.get()));
        } else {
            throw new BookNotFoundException("Book not found with ISBN: " + isbn13);
        }
    }

    @PostMapping
    public ResponseEntity<BookDto> createBook(@Valid @RequestBody CreateBookRequest request) {
        Book book = new Book();
        applyRequest(request, book);
        Book savedBook = bookRepository.save(book);
        return ResponseEntity.ok(BookMapper.toDto(savedBook));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookDto> updateBook(@PathVariable Long id, @Valid @RequestBody UpdateBookRequest request) {
        Optional<Book> existingBook = bookRepository.findById(id);
        if (existingBook.isPresent()) {
            Book book = existingBook.get();
            applyRequest(request, book);
            Book savedBook = bookRepository.save(book);
            return ResponseEntity.ok(BookMapper.toDto(savedBook));
        } else {
            throw new BookNotFoundException(id);
        }
    }

    private void applyRequest(CreateBookRequest request, Book book) {
        var publisher = request.getPublisher() == null ? null : publisherRepository
            .findById(request.getPublisher().getId())
            .orElseThrow(() -> new IllegalArgumentException("Publisher not found"));

        book.setIsbn13(request.getIsbn13());
        book.setTitle(request.getTitle());
        book.setTitleEn(request.getTitleEn());
        book.setPublisher(publisher);
        book.setPublicationDate(request.getPublicationDate());
        book.setEdition(request.getEdition());
        book.setListPrice(request.getListPrice());
        book.setSellingPrice(request.getSellingPrice());
        book.setPages(request.getPages());
        book.setLevel(request.getLevel() == null ? null : Book.TechLevel.valueOf(request.getLevel()));
        book.setVersionInfo(request.getVersionInfo());
        book.setSampleCodeUrl(request.getSampleCodeUrl());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        if (bookRepository.existsById(id)) {
            bookRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } else {
            throw new BookNotFoundException(id);
        }
    }
}
