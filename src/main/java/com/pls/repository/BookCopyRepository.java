package com.pls.repository;

import com.pls.domain.entity.BookCopy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    // @EntityGraph loads each copy's Book in the same query. Without it, showing a page of 20 copies
    // would run 1 + 20 queries, one per book.
    @EntityGraph(attributePaths = "book")
    Page<BookCopy> findByOwnerId(Long ownerId, Pageable pageable);

    // Searching by id AND owner: another user's copy is simply "not found" .
    @EntityGraph(attributePaths = "book")
    Optional<BookCopy> findByIdAndOwnerId(Long id, Long ownerId);
}
