package com.pls.service.observer;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.enums.ReadingStatus;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Observer pattern, the subject: keeps the list of observers and tells each of them about a change.
 * Spring fills the list with every class that implements ReadingStatusObserver,
 * so adding a reaction means adding one class; this class and ReadingService do not change.
 */
@Component
public class ReadingStatusPublisher {

    private final List<ReadingStatusObserver> observers;

    public ReadingStatusPublisher(List<ReadingStatusObserver> observers) {
        this.observers = observers;
    }

    public void statusChanged(ReadingEntry entry, ReadingStatus previousStatus, ReadingStatus newStatus) {
        for (ReadingStatusObserver observer : observers) {
            observer.onStatusChanged(entry, previousStatus, newStatus);
        }
    }
}
