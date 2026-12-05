package com.pls.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Lend a copy either to a registered user (borrowerUsername)
 * or to a person without an account (externalName; externalDescription is optional), never both.
 */
public record LendRequest(

        String borrowerUsername,

        @Size(min = 2, max = 100)
        String externalName,

        @Size(min = 1, max = 255)
        String externalDescription,

        @NotNull
        @PastOrPresent
        LocalDate loanDate,

        @NotNull
        LocalDate dueDate
) {

    @JsonIgnore
    public boolean isToRegisteredUser() {
        return borrowerUsername != null && !borrowerUsername.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "give borrowerUsername or externalName (a name is enough), but not both")
    public boolean isExactlyOneBorrower() {
        boolean anyExternalField = externalName != null || externalDescription != null;
        if (isToRegisteredUser()) {
            return !anyExternalField;
        }
        return externalName != null && !externalName.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message = "must not be before the loan date")
    public boolean isDueDateValid() {
        return loanDate == null || dueDate == null || !dueDate.isBefore(loanDate);
    }
}
