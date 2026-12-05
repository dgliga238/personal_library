package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.LendRequest;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.service.command.CommandExecutor;
import com.pls.service.command.SimpleCommandExecutor;
import com.pls.service.loan.ExternalPersonLoanFactory;
import com.pls.service.loan.RegisteredUserLoanFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoanServiceTest {

    private final LoanRepository loanRepository = mock(LoanRepository.class);
    private final BookCopyRepository bookCopyRepository = mock(BookCopyRepository.class);
    private final RegisteredUserLoanFactory registeredFactory = mock(RegisteredUserLoanFactory.class);
    private final ExternalPersonLoanFactory externalFactory = spy(new ExternalPersonLoanFactory());
    private final CommandExecutor executor = spy(new SimpleCommandExecutor());
    private final LoanService loanService =
            new LoanService(loanRepository, bookCopyRepository, registeredFactory, externalFactory, executor);

    @Test
    @DisplayName("lending to an external person uses the external factory and goes through the executor")
    void picksFactoryAndUsesExecutor() {
        LocalDate today = LocalDate.now();
        BookCopy dune = new BookCopy(Book.builder().title("Dune").authors("Frank Herbert").build(),
                new User("anna", "anna@example.com", "hash"), CopyCondition.GOOD);
        LendRequest request = new LendRequest(null, "Ion", "colleague", today, today.plusDays(7));
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(dune));
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        loanService.lend(7L, 42L, request);

        verify(externalFactory).createLoan(dune, request);
        verify(registeredFactory, never()).createLoan(any(), any());
        verify(executor).execute(any());
    }
}
