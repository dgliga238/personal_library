package com.pls.dto.request;

import com.pls.domain.enums.CopyCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Replaces the copy's own data (PUT, FR-COLL-06, FR-COLL-08). The shared book details cannot be changed
 * (FR-COLL-09). Optional fields sent as null are cleared.
 */
public record UpdateCopyRequest(

        @NotNull
        CopyCondition condition,

        @PastOrPresent
        LocalDate acquisitionDate,

        @Size(max = 1000)
        String note,

        @NotNull
        Boolean lendable
) {
}
