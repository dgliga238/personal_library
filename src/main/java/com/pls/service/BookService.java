package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.dto.request.RecordBorrowingRequest;
import com.pls.dto.request.TrackBookRequest;
import com.pls.repository.BookRepository;
import com.pls.validation.IsbnChecksum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Function;

/**
 * Manages the shared book catalogue. A book with an ISBN exists only once.
 */
@Service
public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    // A book added to your library together with your copy.
    @Transactional
    public Book findOrCreate(CreateCopyRequest request) {
        return findOrCreate(request.isbn(), isbn -> newBook(request, isbn));
    }

    // A book you only want to track on your reading list.
    @Transactional
    public Book findOrCreate(TrackBookRequest request) {
        return findOrCreate(request.isbn(), request.title(), request.authors(), request.genre());
    }

    // A book you borrowed from someone without an account.
    @Transactional
    public Book findOrCreate(RecordBorrowingRequest request) {
        return findOrCreate(request.isbn(), request.title(), request.authors(), request.genre());
    }

    private Book findOrCreate(String isbn, String title, String authors, String genre) {
        return findOrCreate(isbn, normalizedIsbn -> Book.builder()
                .isbn(normalizedIsbn)
                .title(title.trim())
                .authors(authors.trim())
                .genre(blankToNull(genre))
                .build());
    }

    /**
     * Returns the existing book with this ISBN, or creates a new book with createBook.
     * Books without an ISBN cannot be matched reliably, so each of them is a new book.
     */
    private Book findOrCreate(String isbn, Function<String, Book> createBook) {
        String cleanIsbn = blankToNull(isbn);
        if (cleanIsbn == null) {
            return bookRepository.save(createBook.apply(null));
        }
        String normalizedIsbn = IsbnChecksum.normalize(cleanIsbn);
        return bookRepository.findByIsbn(normalizedIsbn)
                .orElseGet(() -> bookRepository.save(createBook.apply(normalizedIsbn)));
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
