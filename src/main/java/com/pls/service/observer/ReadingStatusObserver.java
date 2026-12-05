package com.pls.service.observer;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.enums.ReadingStatus;

/**
 * Observer pattern: anything that wants to react when a reading status changes.
 * previousStatus is null when the book gets its first status.
 */
public interface ReadingStatusObserver {

    void onStatusChanged(ReadingEntry entry, ReadingStatus previousStatus, ReadingStatus newStatus);
}
