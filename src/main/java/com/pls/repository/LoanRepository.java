package com.pls.repository;

import com.pls.domain.entity.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoanRepository extends JpaRepository<Loan, Long> {

    // "Is this copy lent out right now?" An open loan has no return date.
    boolean existsByCopyIdAndReturnDateIsNull(Long copyId);

    // Only the lender may return a loan; for anyone else it is "not found".
    Optional<Loan> findByIdAndLenderId(Long id, Long lenderId);

    @EntityGraph(attributePaths = {"book", "lender", "borrower"})
    Page<Loan> findByLenderId(Long lenderId, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "lender", "borrower"})
    Page<Loan> findByBorrowerId(Long borrowerId, Pageable pageable);
}
