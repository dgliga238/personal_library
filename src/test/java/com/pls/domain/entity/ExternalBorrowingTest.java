package com.pls.domain.entity;

import com.pls.domain.enums.LoanStatus;
import com.pls.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExternalBorrowingTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DEC_10 = LocalDate.of(2026, 12, 10);
    private static final LocalDate DEC_20 = LocalDate.of(2026, 12, 20);

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    @Test
    @DisplayName("keeps who lent the book")
    void keepsLender() {
        ExternalBorrowing borrowing = new ExternalBorrowing(anna, dune, "Ion", "colleague", DEC_1, null);

        assertThat(borrowing.getLenderName()).isEqualTo("Ion");
        assertThat(borrowing.getLenderDescription()).isEqualTo("colleague");
    }

    @Test
    @DisplayName("without a due date the book is never overdue")
    void noDueDate() {
        ExternalBorrowing borrowing = new ExternalBorrowing(anna, dune, "Ion", null, DEC_1, null);

        assertThat(borrowing.status(DEC_20)).isEqualTo(LoanStatus.ACTIVE);
        borrowing.markReturned(DEC_20);
        assertThat(borrowing.status(DEC_20)).isEqualTo(LoanStatus.RETURNED);
    }

    @Test
    @DisplayName("with a due date: overdue after it, returned late if given back after it")
    void withDueDate() {
        ExternalBorrowing borrowing = new ExternalBorrowing(anna, dune, "Ion", null, DEC_1, DEC_10);

        assertThat(borrowing.status(DEC_10)).isEqualTo(LoanStatus.ACTIVE);
        assertThat(borrowing.status(DEC_20)).isEqualTo(LoanStatus.OVERDUE);
        borrowing.markReturned(DEC_20);
        assertThat(borrowing.status(DEC_20)).isEqualTo(LoanStatus.RETURNED_LATE);
    }

    @Test
    @DisplayName("a book cannot be given back twice")
    void returnTwice() {
        ExternalBorrowing borrowing = new ExternalBorrowing(anna, dune, "Ion", null, DEC_1, null);
        borrowing.markReturned(DEC_10);

        assertThatThrownBy(() -> borrowing.markReturned(DEC_20))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("This book was already given back");
        assertThat(borrowing.getReturnedOn()).isEqualTo(DEC_10);
    }
}
