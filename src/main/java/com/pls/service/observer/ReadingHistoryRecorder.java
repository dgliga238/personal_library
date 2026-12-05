package com.pls.service.observer;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.entity.ReadingStatusChange;
import com.pls.domain.enums.ReadingStatus;
import com.pls.repository.ReadingStatusChangeRepository;
import org.springframework.stereotype.Component;

// Observer: writes one history line for every status change.
// Runs in the same transaction, so a status change is never saved without its history line.
@Component
public class ReadingHistoryRecorder implements ReadingStatusObserver {

    private final ReadingStatusChangeRepository changeRepository;

    public ReadingHistoryRecorder(ReadingStatusChangeRepository changeRepository) {
        this.changeRepository = changeRepository;
    }

    @Override
    public void onStatusChanged(ReadingEntry entry, ReadingStatus previousStatus, ReadingStatus newStatus) {
        changeRepository.save(new ReadingStatusChange(entry, previousStatus, newStatus));
    }
}
