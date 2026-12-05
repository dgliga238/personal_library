package com.pls.service.command;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.LendRequest;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.service.loan.ExternalPersonLoanFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoanCommandsTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

    private final BookCopyRepository bookCopyRepository = mock(BookCopyRepository.class);
    private final LoanRepository loanRepository = mock(LoanRepository.class);
    private final BookCopy dune = new BookCopy(Book.builder().title("Dune").authors("Frank Herbert").build(),
            new User("anna", "anna@example.com", "hash"), CopyCondition.GOOD);
    private final LendRequest toIon = new LendRequest(null, "Ion", "colleague", TODAY, TODAY.plusDays(7));

    private LendCopyCommand lendCommand() {
        return new LendCopyCommand(7L, 42L, toIon, new ExternalPersonLoanFactory(), bookCopyRepository, loanRepository);
    }

    @Test
    @DisplayName("LendCopyCommand saves a new loan made by the factory")
    void lendSavesLoan() {
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(dune));
        when(loanRepository.save(any(Loan.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Loan loan = lendCommand().execute();

        assertEquals("Ion", loan.getExternalBorrowerName());
        verify(loanRepository).save(loan);
    }

    @Test
    @DisplayName("LendCopyCommand: copy not mine -> 404; already on loan or not lendable -> 409")
    void lendRules() {
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> lendCommand().execute());

        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(dune));
        when(loanRepository.existsByCopyIdAndReturnDateIsNull(42L)).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> lendCommand().execute());

        when(loanRepository.existsByCopyIdAndReturnDateIsNull(42L)).thenReturn(false);
        dune.setLendable(false);
        assertThrows(BusinessRuleException.class, () -> lendCommand().execute());

        verify(loanRepository, never()).save(any(Loan.class));
    }

    @Test
    @DisplayName("ReturnLoanCommand closes the loan with today's date; returning twice -> 409")
    void returnLoan() {
        Loan loan = new Loan(dune, TODAY.minusDays(3), TODAY.plusDays(4));
        when(loanRepository.findByIdAndLenderId(5L, 7L)).thenReturn(Optional.of(loan));
        ReturnLoanCommand command = new ReturnLoanCommand(7L, 5L, TODAY, loanRepository);

        command.execute();

        assertFalse(loan.isOpen());
        assertEquals(TODAY, loan.getReturnDate());
        assertThrows(BusinessRuleException.class, command::execute);
    }

    @Test
    @DisplayName("ReturnLoanCommand: a loan that is not mine (e.g. I am the borrower) -> 404")
    void returnOnlyByLender() {
        when(loanRepository.findByIdAndLenderId(5L, 8L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> new ReturnLoanCommand(8L, 5L, TODAY, loanRepository).execute());
    }
}
