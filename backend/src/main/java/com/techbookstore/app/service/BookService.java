package com.techbookstore.app.service;

import com.techbookstore.app.dto.BookDto;
import com.techbookstore.app.dto.CreateBookRequest;
import com.techbookstore.app.dto.UpdateBookRequest;
import com.techbookstore.app.entity.Book;
import com.techbookstore.app.exception.BookNotFoundException;
import com.techbookstore.app.mapper.BookMapper;
import com.techbookstore.app.repository.BookRepository;
import com.techbookstore.app.repository.PublisherRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BookService {
    private final BookRepository bookRepository;
    private final PublisherRepository publisherRepository;

    public BookService(BookRepository bookRepository, PublisherRepository publisherRepository) {
        this.bookRepository = bookRepository;
        this.publisherRepository = publisherRepository;
    }

    public Page<BookDto> getAllBooks(String keyword, Pageable pageable) {
        Page<Book> books = keyword != null && !keyword.trim().isEmpty()
            ? bookRepository.findByKeyword(keyword.trim(), pageable)
            : bookRepository.findAll(pageable);
        return books.map(BookMapper::toDto);
    }

    public BookDto getBookById(Long id) {
        return BookMapper.toDto(bookRepository.findById(id)
            .orElseThrow(() -> new BookNotFoundException(id)));
    }

    public BookDto getBookByIsbn(String isbn13) {
        return BookMapper.toDto(bookRepository.findByIsbn13(isbn13)
            .orElseThrow(() -> new BookNotFoundException("Book not found with ISBN: " + isbn13)));
    }

    @Transactional
    public BookDto createBook(CreateBookRequest request) {
        Book book = new Book();
        applyRequest(request, book);
        return BookMapper.toDto(bookRepository.save(book));
    }

    @Transactional
    public BookDto updateBook(Long id, UpdateBookRequest request) {
        Book book = bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
        applyRequest(request, book);
        return BookMapper.toDto(bookRepository.save(book));
    }

    @Transactional
    public void deleteBook(Long id) {
        if (!bookRepository.existsById(id)) {
            throw new BookNotFoundException(id);
        }
        bookRepository.deleteById(id);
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
}
