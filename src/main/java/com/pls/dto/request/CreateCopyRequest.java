package com.pls.dto.request;

import com.pls.domain.enums.CopyCondition;
import com.pls.validation.ValidIsbn;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Adds a copy to the user's library : the book details plus the copy's own data.
 * If a book with the same ISBN already exists, the existing book is reused and the book details sent
 * here are ignored .
 */
public record CreateCopyRequest(

        @ValidIsbn
        String isbn,

        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        @Size(max = 500)
        String authors,

        @Size(max = 255)
        String publisher,

        @Positive
        Integer publicationYear,

        @Size(max = 50)
        String genre,

        @Size(max = 50)
        String language,

        @Positive
        Integer pageCount,

        @NotNull
        CopyCondition condition,

        @PastOrPresent
        LocalDate acquisitionDate,

        @Size(max = 1000)
        String note,

        // Null means "use the default": new copies are lendable (BR-VIS-03).
        Boolean lendable
) {
}
