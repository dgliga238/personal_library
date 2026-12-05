package com.pls.domain.entity;

import com.pls.domain.enums.CopyCondition;
import com.pls.domain.enums.LoanStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoanTest {

    private static final LocalDate LOAN_DATE = LocalDate.of(2026, 11, 1);
    private static final LocalDate DUE_DATE = LocalDate.of(2026, 11, 15);

    private Loan newLoan() {
        User anna = new User("anna", "anna@example.com", "hash");
        Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();
        return new Loan(new BookCopy(dune, anna, CopyCondition.GOOD), LOAN_DATE, DUE_DATE);
    }

    @Test
    @DisplayName("a new loan takes book and lender from the copy and is open")
    void newLoanTakesBookAndLenderFromCopy() {
        Loan loan = newLoan();

        assertEquals("Dune", loan.getBook().getTitle());
        assertEquals("anna", loan.getLender().getUsername());
        assertTrue(loan.isOpen());
    }

    @Test
    @DisplayName("status: ACTIVE until the due date, OVERDUE after it")
    void activeThenOverdue() {
        Loan loan = newLoan();

        assertEquals(LoanStatus.ACTIVE, loan.status(DUE_DATE));
        assertEquals(LoanStatus.OVERDUE, loan.status(DUE_DATE.plusDays(1)));
    }

    @Test
    @DisplayName("status after return: RETURNED on time, RETURNED_LATE after the due date")
    void returnedOnTimeOrLate() {
        Loan onTime = newLoan();
        onTime.markReturned(DUE_DATE);
        Loan late = newLoan();
        late.markReturned(DUE_DATE.plusDays(3));

        assertFalse(onTime.isOpen());
        assertEquals(LoanStatus.RETURNED, onTime.status(DUE_DATE.plusDays(30)));
        assertEquals(LoanStatus.RETURNED_LATE, late.status(DUE_DATE.plusDays(30)));
    }
}
