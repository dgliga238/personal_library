package com.pls.dto.response;

import com.pls.domain.enums.CopyCondition;

import java.time.Instant;
import java.time.LocalDate;

/**
 * The owner's own view of a copy, including private data such as the copy note.
 * Never returned to other users .
 */
public record BookCopyResponse(
        Long id,
        BookResponse book,
        CopyCondition condition,
        LocalDate acquisitionDate,
        String note,
        boolean lendable,
        Instant dateAdded
) implements CopyView {
}
