package com.pls.dto.response;

import com.pls.domain.enums.ReadingStatus;

import java.time.Instant;

public record StatusChangeResponse(
        ReadingStatus previousStatus,
        ReadingStatus newStatus,
        Instant changedAt
) {
}
