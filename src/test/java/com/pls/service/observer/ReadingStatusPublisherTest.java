package com.pls.service.observer;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.entity.ReadingStatusChange;
import com.pls.domain.enums.ReadingStatus;
import com.pls.repository.ReadingStatusChangeRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ReadingStatusPublisherTest {

    private final ReadingEntry entry = mock(ReadingEntry.class);

    @Test
    @DisplayName("the publisher tells every observer about the change")
    void notifiesAllObservers() {
        ReadingStatusObserver first = mock(ReadingStatusObserver.class);
        ReadingStatusObserver second = mock(ReadingStatusObserver.class);
        ReadingStatusPublisher publisher = new ReadingStatusPublisher(List.of(first, second));

        publisher.statusChanged(entry, ReadingStatus.TO_READ, ReadingStatus.CURRENTLY_READING);

        verify(first).onStatusChanged(entry, ReadingStatus.TO_READ, ReadingStatus.CURRENTLY_READING);
        verify(second).onStatusChanged(entry, ReadingStatus.TO_READ, ReadingStatus.CURRENTLY_READING);
    }

    @Test
    @DisplayName("ReadingHistoryRecorder saves one history line with the old and the new status")
    void recorderSavesHistoryLine() {
        ReadingStatusChangeRepository repository = mock(ReadingStatusChangeRepository.class);
        ReadingHistoryRecorder recorder = new ReadingHistoryRecorder(repository);

        recorder.onStatusChanged(entry, null, ReadingStatus.READ);

        ArgumentCaptor<ReadingStatusChange> saved = ArgumentCaptor.forClass(ReadingStatusChange.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getReadingEntry()).isSameAs(entry);
        assertThat(saved.getValue().getPreviousStatus()).isNull();
        assertThat(saved.getValue().getNewStatus()).isEqualTo(ReadingStatus.READ);
    }
}
