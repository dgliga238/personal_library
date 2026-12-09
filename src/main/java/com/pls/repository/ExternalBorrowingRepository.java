package com.pls.repository;

import com.pls.domain.entity.ExternalBorrowing;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExternalBorrowingRepository extends JpaRepository<ExternalBorrowing, Long> {

    // Someone else's record is "not found", exactly like a record that does not exist.
    @EntityGraph(attributePaths = "book")
    Optional<ExternalBorrowing> findByIdAndBorrowerId(Long id, Long borrowerId);

    @EntityGraph(attributePaths = "book")
    Page<ExternalBorrowing> findByBorrowerId(Long borrowerId, Pageable pageable);
}
