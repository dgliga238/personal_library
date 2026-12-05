package com.pls.dto.response;

import com.pls.domain.enums.Availability;
import com.pls.domain.enums.CopyCondition;

// A copy as other users see it: no private note, no acquisition date, no borrower.
public record PublicCopyResponse(
        Long id,
        BookResponse book,
        CopyCondition condition,
        Availability availability
) implements CopyView {
}
