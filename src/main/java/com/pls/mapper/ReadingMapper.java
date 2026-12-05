package com.pls.mapper;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.entity.ReadingStatusChange;
import com.pls.dto.response.ReadingEntryResponse;
import com.pls.dto.response.StatusChangeResponse;

public final class ReadingMapper {

    private ReadingMapper() {
    }

    public static ReadingEntryResponse toResponse(ReadingEntry entry) {
        return new ReadingEntryResponse(
                BookMapper.toResponse(entry.getBook()),
                entry.getStatus(),
                entry.getRating(),
                entry.getUpdatedAt());
    }

    public static StatusChangeResponse toResponse(ReadingStatusChange change) {
        return new StatusChangeResponse(change.getPreviousStatus(), change.getNewStatus(), change.getChangedAt());
    }
}
