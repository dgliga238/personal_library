package com.pls.dto.response;

import com.pls.domain.enums.LoanStatus;

import java.time.LocalDate;

public record LoanResponse(
        Long id,
        Long copyId,
        BookResponse book,
        String lenderUsername,
        String borrowerUsername,
        String externalName,
        String externalDescription,
        LocalDate loanDate,
        LocalDate dueDate,
        LocalDate returnDate,
        LoanStatus status
) {
}
