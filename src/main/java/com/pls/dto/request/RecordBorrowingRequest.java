package com.pls.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.pls.validation.ValidIsbn;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * A book you borrowed from someone without an account: the book, who lent it, and the dates.
 * If a book with the same ISBN already exists, that book is used and the other book details are ignored.
 */
public record RecordBorrowingRequest(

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

        @NotBlank
        @Size(min = 2, max = 100)
        String lenderName,

        @Size(max = 255)
        String lenderDescription,

        @NotNull
        @PastOrPresent
        LocalDate borrowedOn,

        LocalDate dueDate
) {

    @JsonIgnore
    @AssertTrue(message = "must not be before borrowedOn")
    public boolean isDueDateValid() {
        return dueDate == null || borrowedOn == null || !dueDate.isBefore(borrowedOn);
    }
}
