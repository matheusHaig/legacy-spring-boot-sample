package com.techbookstore.app.mapper;

import com.techbookstore.app.entity.Book;
import com.techbookstore.app.dto.*;

public final class BookMapper {
    private BookMapper() {}

    public static BookDto toDto(Book book) {
        if (book == null) return null;
        BookDto dto = new BookDto();

        dto.setId(book.getId());
        dto.setIsbn13(book.getIsbn13());
        dto.setTitle(book.getTitle());
        dto.setTitleEn(book.getTitleEn());
        dto.setPublisherName(book.getPublisher() != null ? book.getPublisher().getName() : null);
        dto.setPublicationDate(book.getPublicationDate());
        dto.setEdition(book.getEdition());
        dto.setListPrice(book.getListPrice());
        dto.setSellingPrice(book.getSellingPrice());
        dto.setPages(book.getPages());
        dto.setLevel(book.getLevel() != null ? book.getLevel().toString() : null);
        dto.setVersionInfo(book.getVersionInfo());
        dto.setSampleCodeUrl(book.getSampleCodeUrl());

        return dto;
    }
}
