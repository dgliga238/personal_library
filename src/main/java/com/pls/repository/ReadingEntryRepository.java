package com.pls.repository;

import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.enums.ReadingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReadingEntryRepository extends JpaRepository<ReadingEntry, Long> {

    @EntityGraph(attributePaths = "book")
    Optional<ReadingEntry> findByUserIdAndBookId(Long userId, Long bookId);

    @EntityGraph(attributePaths = "book")
    Page<ReadingEntry> findByUserId(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = "book")
    Page<ReadingEntry> findByUserIdAndStatus(Long userId, ReadingStatus status, Pageable pageable);
}
