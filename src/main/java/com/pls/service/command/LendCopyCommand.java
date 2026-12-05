package com.pls.service.command;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.dto.request.LendRequest;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.service.loan.LoanFactory;

// Lend one of my copies. The factory it receives decides whether the borrower is a user or an external person.
public class LendCopyCommand implements LoanCommand {

    private final Long lenderId;
    private final Long copyId;
    private final LendRequest request;
    private final LoanFactory loanFactory;
    private final BookCopyRepository bookCopyRepository;
    private final LoanRepository loanRepository;

    public LendCopyCommand(Long lenderId, Long copyId, LendRequest request, LoanFactory loanFactory,
                           BookCopyRepository bookCopyRepository, LoanRepository loanRepository) {
        this.lenderId = lenderId;
        this.copyId = copyId;
        this.request = request;
        this.loanFactory = loanFactory;
        this.bookCopyRepository = bookCopyRepository;
        this.loanRepository = loanRepository;
    }

    @Override
    public Loan execute() {
        BookCopy copy = bookCopyRepository.findByIdAndOwnerId(copyId, lenderId)
                .orElseThrow(() -> new ResourceNotFoundException("Book copy " + copyId + " not found"));
        if (loanRepository.existsByCopyIdAndReturnDateIsNull(copyId)) {
            throw new BusinessRuleException("This copy is already on loan");
        }
        if (!copy.isLendable()) {
            throw new BusinessRuleException("This copy is marked as not lendable");
        }
        Loan loan = loanFactory.createLoan(copy, request);
        return loanRepository.save(loan);
    }

    @Override
    public String describe() {
        return "user " + lenderId + " LEND copy " + copyId;
    }
}
