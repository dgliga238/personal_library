package com.pls.dto.response;

import com.pls.domain.enums.LoanStatus;

import java.time.LocalDate;

public record ExternalBorrowingResponse(
        Long id,
        BookResponse book,
        String lenderName,
        String lenderDescription,
        LocalDate borrowedOn,
        LocalDate dueDate,
        LocalDate returnedOn,
        LoanStatus status
) {
}
