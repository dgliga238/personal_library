package com.pls.mapper;

import com.pls.domain.entity.Loan;
import com.pls.dto.response.LoanResponse;

import java.time.LocalDate;

public final class LoanMapper {

    private LoanMapper() {
    }

    public static LoanResponse toResponse(Loan loan, LocalDate today) {
        return new LoanResponse(
                loan.getId(),
                loan.getCopy() == null ? null : loan.getCopy().getId(),
                BookMapper.toResponse(loan.getBook()),
                loan.getLender().getUsername(),
                loan.getBorrower() == null ? null : loan.getBorrower().getUsername(),
                loan.getExternalBorrowerName(),
                loan.getExternalBorrowerDescription(),
                loan.getLoanDate(),
                loan.getDueDate(),
                loan.getReturnDate(),
                loan.status(today));
    }
}
