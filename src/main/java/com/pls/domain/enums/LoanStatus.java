package com.pls.domain.enums;

// Not stored in the database: always computed from the loan's dates and today's date.
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    RETURNED,
    RETURNED_LATE
}
