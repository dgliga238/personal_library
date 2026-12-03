package com.pls.dto.response;

/**
 * Shared book details. Contains nothing personal, so both the owner view and the public view may include it.
 */
public record BookResponse(
        Long id,
        String isbn,
        String title,
        String authors,
        String publisher,
        Integer publicationYear,
        String genre,
        String language,
        Integer pageCount
) {
}
