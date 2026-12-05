package com.pls.service.loan;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.dto.request.LendRequest;
import org.springframework.stereotype.Component;

// Creates a loan to someone without an account: a name, and a short description if one was given.
@Component
public class ExternalPersonLoanFactory extends LoanFactory {

    @Override
    public Loan createLoan(BookCopy copy, LendRequest request) {
        Loan loan = newLoan(copy, request);
        String description = request.externalDescription() == null || request.externalDescription().isBlank()
                ? null : request.externalDescription().trim();
        loan.lendToExternalPerson(request.externalName().trim(), description);
        return loan;
    }
}
