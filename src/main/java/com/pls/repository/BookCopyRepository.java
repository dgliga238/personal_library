package com.pls.repository;

import com.pls.domain.entity.BookCopy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

// JpaSpecificationExecutor adds findAll(Specification, Pageable): a query built from search conditions.
public interface BookCopyRepository extends JpaRepository<BookCopy, Long>, JpaSpecificationExecutor<BookCopy> {

    // @EntityGraph loads each copy's Book in the same query. Without it, showing a page of 20 copies
    // would run 1 + 20 queries, one per book.
    @EntityGraph(attributePaths = "book")
    Page<BookCopy> findAll(Specification<BookCopy> specification, Pageable pageable);

    // Searching by id AND owner: another user's copy is simply "not found".
    @EntityGraph(attributePaths = "book")
    Optional<BookCopy> findByIdAndOwnerId(Long id, Long ownerId);

    long countByOwnerId(Long ownerId);
}
