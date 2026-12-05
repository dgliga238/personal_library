package com.pls.service.command;

import com.pls.domain.entity.Loan;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.LoanRepository;

import java.time.LocalDate;

// Record that a lent copy came back today. Only the lender can do this.
public class ReturnLoanCommand implements LoanCommand {

    private final Long lenderId;
    private final Long loanId;
    private final LocalDate today;
    private final LoanRepository loanRepository;

    public ReturnLoanCommand(Long lenderId, Long loanId, LocalDate today, LoanRepository loanRepository) {
        this.lenderId = lenderId;
        this.loanId = loanId;
        this.today = today;
        this.loanRepository = loanRepository;
    }

    @Override
    public Loan execute() {
        Loan loan = loanRepository.findByIdAndLenderId(loanId, lenderId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan " + loanId + " not found"));
        if (!loan.isOpen()) {
            throw new BusinessRuleException("This loan was already returned");
        }
        loan.markReturned(today);
        return loan;
    }

    @Override
    public String describe() {
        return "user " + lenderId + " RETURN loan " + loanId;
    }
}
