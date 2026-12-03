package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.repository.BookRepository;
import com.pls.validation.IsbnChecksum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the shared book catalogue. A book with an ISBN exists only once .
 */
@Service
public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    /**
     * Returns the existing book with the request's ISBN, or creates a new book.
     * Books without an ISBN cannot be matched reliably, so each of them is a new book.
     */
    @Transactional
    public Book findOrCreate(CreateCopyRequest request) {
        String isbn = blankToNull(request.isbn());
        if (isbn == null) {
            return bookRepository.save(newBook(request, null));
        }
        String normalizedIsbn = IsbnChecksum.normalize(isbn);
        return bookRepository.findByIsbn(normalizedIsbn)
                .orElseGet(() -> bookRepository.save(newBook(request, normalizedIsbn)));
    }

    private static Book newBook(CreateCopyRequest request, String normalizedIsbn) {
        return Book.builder()
                .isbn(normalizedIsbn)
                .title(request.title().trim())
                .authors(request.authors().trim())
                .publisher(blankToNull(request.publisher()))
                .publicationYear(request.publicationYear())
                .genre(blankToNull(request.genre()))
                .language(blankToNull(request.language()))
                .pageCount(request.pageCount())
                .build();
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
