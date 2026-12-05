package com.pls.dto.request;

import com.pls.domain.enums.ReadingStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(@NotNull ReadingStatus status) {
}
