package com.pls.dto.response;

import com.pls.domain.enums.ReadingStatus;

import java.time.Instant;

public record ReadingEntryResponse(
        BookResponse book,
        ReadingStatus status,
        Integer rating,
        Instant updatedAt
) {
}
