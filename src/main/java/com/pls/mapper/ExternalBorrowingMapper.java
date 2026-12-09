package com.pls.mapper;

import com.pls.domain.entity.ExternalBorrowing;
import com.pls.dto.response.ExternalBorrowingResponse;

import java.time.LocalDate;

public final class ExternalBorrowingMapper {

    private ExternalBorrowingMapper() {
    }

    public static ExternalBorrowingResponse toResponse(ExternalBorrowing borrowing, LocalDate today) {
        return new ExternalBorrowingResponse(
                borrowing.getId(),
                BookMapper.toResponse(borrowing.getBook()),
                borrowing.getLenderName(),
                borrowing.getLenderDescription(),
                borrowing.getBorrowedOn(),
                borrowing.getDueDate(),
                borrowing.getReturnedOn(),
                borrowing.status(today));
    }
}
