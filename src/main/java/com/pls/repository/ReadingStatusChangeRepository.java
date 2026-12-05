package com.pls.repository;

import com.pls.domain.entity.ReadingStatusChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReadingStatusChangeRepository extends JpaRepository<ReadingStatusChange, Long> {

    // Oldest first, so the history reads like a story.
    List<ReadingStatusChange> findByReadingEntryIdOrderByChangedAtAscIdAsc(Long readingEntryId);
}
