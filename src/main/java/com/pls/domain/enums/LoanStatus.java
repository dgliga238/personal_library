package com.pls.domain.enums;

import java.time.LocalDate;

// Not stored in the database: always computed from the loan's dates and today's date.
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    RETURNED,
    RETURNED_LATE;

    // Used for both kinds of borrowing. Without a due date a book can never be overdue or late.
    public static LoanStatus of(LocalDate dueDate, LocalDate returnDate, LocalDate today) {
        if (returnDate == null) {
            return dueDate != null && today.isAfter(dueDate) ? OVERDUE : ACTIVE;
        }
        return dueDate != null && returnDate.isAfter(dueDate) ? RETURNED_LATE : RETURNED;
    }
}
