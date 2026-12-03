package com.pls.mapper;

import com.pls.domain.entity.Book;
import com.pls.dto.response.BookResponse;

public final class BookMapper {

    private BookMapper() {
    }

    public static BookResponse toResponse(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthors(),
                book.getPublisher(),
                book.getPublicationYear(),
                book.getGenre(),
                book.getLanguage(),
                book.getPageCount());
    }
}
