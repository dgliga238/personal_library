package com.pls.domain.entity;

import com.pls.domain.enums.ReadingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

// One line of reading history. Written once by ReadingHistoryRecorder, never changed.
@Entity
@Table(name = "reading_status_changes")
public class ReadingStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reading_entry_id", nullable = false, updatable = false)
    private ReadingEntry readingEntry;

    // Null for the very first status of a book.
    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20, updatable = false)
    private ReadingStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 20, nullable = false, updatable = false)
    private ReadingStatus newStatus;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected ReadingStatusChange() {
    }

    public ReadingStatusChange(ReadingEntry readingEntry, ReadingStatus previousStatus, ReadingStatus newStatus) {
        this.readingEntry = readingEntry;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
    }

    @PrePersist
    void onCreate() {
        changedAt = Instant.now();
    }

    public ReadingEntry getReadingEntry() {
        return readingEntry;
    }

    public ReadingStatus getPreviousStatus() {
        return previousStatus;
    }

    public ReadingStatus getNewStatus() {
        return newStatus;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
