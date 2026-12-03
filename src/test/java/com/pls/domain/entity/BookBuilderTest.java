package com.pls.domain.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookBuilderTest {

    @Test
    @DisplayName("builds a book with only the two required fields")
    void buildsWithRequiredFieldsOnly() {
        Book book = Book.builder()
                .title("Dune")
                .authors("Frank Herbert")
                .build();

        assertEquals("Dune", book.getTitle());
        assertEquals("Frank Herbert", book.getAuthors());
        assertNull(book.getIsbn());
        assertNull(book.getPublisher());
        assertNull(book.getPublicationYear());
        assertNull(book.getGenre());
        assertNull(book.getLanguage());
        assertNull(book.getPageCount());
    }

    @Test
    @DisplayName("copies every optional field into the book")
    void buildsWithAllFields() {
        Book book = Book.builder()
                .isbn("9780441013593")
                .title("Dune")
                .authors("Frank Herbert")
                .publisher("Ace")
                .publicationYear(1965)
                .genre("Science fiction")
                .language("English")
                .pageCount(412)
                .build();

        assertEquals("9780441013593", book.getIsbn());
        assertEquals("Ace", book.getPublisher());
        assertEquals(1965, book.getPublicationYear());
        assertEquals("Science fiction", book.getGenre());
        assertEquals("English", book.getLanguage());
        assertEquals(412, book.getPageCount());
    }

    @Test
    @DisplayName("the order of the builder calls does not matter")
    void orderDoesNotMatter() {
        Book book = Book.builder()
                .pageCount(310)
                .authors("J.R.R. Tolkien")
                .title("The Hobbit")
                .build();

        assertEquals("The Hobbit", book.getTitle());
        assertEquals(310, book.getPageCount());
    }

    @Test
    @DisplayName("id and createdAt are empty until the database saves the book")
    void idAndCreatedAtAreSetLater() {
        Book book = Book.builder().title("Dune").authors("Frank Herbert").build();

        assertNull(book.getId());
        assertNull(book.getCreatedAt());
    }

    @Test
    @DisplayName("each build() call creates a new, separate Book")
    void eachBuildCreatesNewObject() {
        Book.Builder builder = Book.builder().title("Dune").authors("Frank Herbert");

        assertNotSame(builder.build(), builder.build());
    }

    @Test
    @DisplayName("rejects a book without a title")
    void rejectsMissingTitle() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> Book.builder().authors("Frank Herbert").build());

        assertEquals("Book title is required", error.getMessage());
    }

    @Test
    @DisplayName("rejects a title that is only spaces")
    void rejectsBlankTitle() {
        assertThrows(IllegalStateException.class,
                () -> Book.builder().title("   ").authors("Frank Herbert").build());
    }

    @Test
    @DisplayName("rejects a book without authors")
    void rejectsMissingAuthors() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> Book.builder().title("Dune").build());

        assertEquals("Book authors are required", error.getMessage());
    }

    @Test
    @DisplayName("rejects authors that are only spaces")
    void rejectsBlankAuthors() {
        assertThrows(IllegalStateException.class,
                () -> Book.builder().title("Dune").authors("  ").build());
    }
}
