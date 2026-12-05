package com.pls.service.loan;

import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.domain.entity.User;
import com.pls.dto.request.LendRequest;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.UserRepository;
import org.springframework.stereotype.Component;

// Creates a loan to a registered user: find the user by username; nobody can lend to themselves.
@Component
public class RegisteredUserLoanFactory extends LoanFactory {

    private final UserRepository userRepository;

    public RegisteredUserLoanFactory(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Loan createLoan(BookCopy copy, LendRequest request) {
        User borrower = userRepository.findByUsernameIgnoreCase(request.borrowerUsername().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User " + request.borrowerUsername() + " not found"));
        if (borrower.getId().equals(copy.getOwner().getId())) {
            throw new BusinessRuleException("You cannot lend a book to yourself");
        }
        Loan loan = newLoan(copy, request);
        loan.lendToUser(borrower);
        return loan;
    }
}
