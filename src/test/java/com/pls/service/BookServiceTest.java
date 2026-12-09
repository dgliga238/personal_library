package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.enums.ReadingStatus;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.dto.request.TrackBookRequest;
import com.pls.domain.enums.CopyCondition;
import com.pls.repository.BookRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    private static CreateCopyRequest request(String isbn) {
        return new CreateCopyRequest(isbn, "  Clean Code ", "Robert C. Martin", " ", 2008, "Programming",
                null, 464, CopyCondition.GOOD, null, null, null);
    }

    @Test
    @DisplayName("reuses the existing book when the ISBN is already known")
    void reusesExistingBook() {
        Book existing = Book.builder().isbn("9780132350884").title("Clean Code").authors("Robert C. Martin").build();
        when(bookRepository.findByIsbn("9780132350884")).thenReturn(Optional.of(existing));

        Book result = bookService.findOrCreate(request("978-0-13-235088-4"));

        assertSame(existing, result);
        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("creates a new book with the normalised ISBN when it is unknown")
    void createsBookWithNormalizedIsbn() {
        when(bookRepository.findByIsbn("9780132350884")).thenReturn(Optional.empty());
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book result = bookService.findOrCreate(request("978-0-13-235088-4"));

        assertEquals("9780132350884", result.getIsbn());
        assertEquals("Clean Code", result.getTitle());
        assertNull(result.getPublisher());
        assertEquals(464, result.getPageCount());
    }

    @Test
    @DisplayName("always creates a new book when no ISBN is given")
    void createsBookWithoutIsbn() {
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        bookService.findOrCreate(request(null));

        ArgumentCaptor<Book> saved = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(saved.capture());
        assertNull(saved.getValue().getIsbn());
        verify(bookRepository, never()).findByIsbn(any());
    }

    @Test
    @DisplayName("a book for the reading list is found by ISBN in the same way")
    void readingListBookReusesExistingBook() {
        Book existing = Book.builder().isbn("9780132350884").title("Clean Code").authors("Robert C. Martin").build();
        when(bookRepository.findByIsbn("9780132350884")).thenReturn(Optional.of(existing));

        Book result = bookService.findOrCreate(new TrackBookRequest("978-0-13-235088-4", "Other title", "Someone",
                null, ReadingStatus.TO_READ));

        assertSame(existing, result);
        verify(bookRepository, never()).save(any());
    }

    @Test
    @DisplayName("a book for the reading list without ISBN is created from title and author")
    void readingListBookIsCreated() {
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Book result = bookService.findOrCreate(new TrackBookRequest(" ", " The Hobbit ", "J. R. R. Tolkien",
                "Fantasy", ReadingStatus.TO_READ));

        assertNull(result.getIsbn());
        assertEquals("The Hobbit", result.getTitle());
        assertEquals("Fantasy", result.getGenre());
    }
}
