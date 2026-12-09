package com.pls.dto.request;

import com.pls.domain.enums.ReadingStatus;
import com.pls.validation.ValidIsbn;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Tracks the reading of a book you do not have in your library, e.g. for a "want to read" list.
 * If a book with the same ISBN already exists, that book is used and the other details are ignored.
 */
public record TrackBookRequest(

        @ValidIsbn
        String isbn,

        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        @Size(max = 500)
        String authors,

        @Size(max = 50)
        String genre,

        @NotNull
        ReadingStatus status
) {
}
