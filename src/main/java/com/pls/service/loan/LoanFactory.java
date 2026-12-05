package com.pls.service.loan;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.dto.request.LendRequest;

/**
 * Factory Method pattern: createLoan is the factory method. Each subclass decides how a loan is created
 * for its kind of borrower (a registered user or an external person). The code that lends a book
 * only knows this class, not the subclasses.
 */
public abstract class LoanFactory {

    public abstract Loan createLoan(BookCopy copy, LendRequest request);

    // The part that is the same for every kind of loan.
    protected Loan newLoan(BookCopy copy, LendRequest request) {
        return new Loan(copy, request.loanDate(), request.dueDate());
    }
}
