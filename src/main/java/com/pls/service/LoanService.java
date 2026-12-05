package com.pls.service;

import com.pls.domain.entity.Loan;
import com.pls.dto.request.LendRequest;
import com.pls.dto.response.LoanResponse;
import com.pls.dto.response.PageResponse;
import com.pls.mapper.LoanMapper;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.service.command.CommandExecutor;
import com.pls.service.command.LendCopyCommand;
import com.pls.service.command.ReturnLoanCommand;
import com.pls.service.loan.ExternalPersonLoanFactory;
import com.pls.service.loan.LoanFactory;
import com.pls.service.loan.RegisteredUserLoanFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final BookCopyRepository bookCopyRepository;
    private final RegisteredUserLoanFactory registeredUserLoanFactory;
    private final ExternalPersonLoanFactory externalPersonLoanFactory;
    private final CommandExecutor commandExecutor;

    public LoanService(LoanRepository loanRepository, BookCopyRepository bookCopyRepository,
                       RegisteredUserLoanFactory registeredUserLoanFactory,
                       ExternalPersonLoanFactory externalPersonLoanFactory,
                       CommandExecutor commandExecutor) {
        this.loanRepository = loanRepository;
        this.bookCopyRepository = bookCopyRepository;
        this.registeredUserLoanFactory = registeredUserLoanFactory;
        this.externalPersonLoanFactory = externalPersonLoanFactory;
        this.commandExecutor = commandExecutor;
    }

    // One transaction: if anything fails, no loan is saved.
    @Transactional
    public LoanResponse lend(Long lenderId, Long copyId, LendRequest request) {
        // The only place that looks at the kind of borrower: from here on, only "a LoanFactory" is used.
        LoanFactory factory = request.isToRegisteredUser() ? registeredUserLoanFactory : externalPersonLoanFactory;
        LendCopyCommand command = new LendCopyCommand(lenderId, copyId, request, factory,
                bookCopyRepository, loanRepository);
        Loan loan = commandExecutor.execute(command);
        return LoanMapper.toResponse(loan, LocalDate.now());
    }

    @Transactional
    public LoanResponse returnLoan(Long lenderId, Long loanId) {
        LocalDate today = LocalDate.now();
        Loan loan = commandExecutor.execute(new ReturnLoanCommand(lenderId, loanId, today, loanRepository));
        return LoanMapper.toResponse(loan, today);
    }

    // Books I lent to others, newest first. Returned loans are included, so this is also the history.
    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> listLent(Long lenderId, int page, int size) {
        LocalDate today = LocalDate.now();
        return PageResponse.of(loanRepository.findByLenderId(lenderId, newestFirst(page, size)),
                loan -> LoanMapper.toResponse(loan, today));
    }

    // Books I borrowed from other registered users. Read-only for the borrower.
    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> listBorrowed(Long borrowerId, int page, int size) {
        LocalDate today = LocalDate.now();
        return PageResponse.of(loanRepository.findByBorrowerId(borrowerId, newestFirst(page, size)),
                loan -> LoanMapper.toResponse(loan, today));
    }

    private static PageRequest newestFirst(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "loanDate").and(Sort.by(Sort.Direction.DESC, "id")));
    }
}
