package com.pls.controller;

import com.pls.dto.request.RecordBorrowingRequest;
import com.pls.dto.response.ExternalBorrowingResponse;
import com.pls.dto.response.PageResponse;
import com.pls.security.SecurityUser;
import com.pls.service.ExternalBorrowingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Books I borrowed from people without an account.
@RestController
@RequestMapping("/api/v1/me/borrowings")
public class ExternalBorrowingController {

    private final ExternalBorrowingService borrowingService;

    public ExternalBorrowingController(ExternalBorrowingService borrowingService) {
        this.borrowingService = borrowingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExternalBorrowingResponse record(@AuthenticationPrincipal SecurityUser currentUser,
                                            @Valid @RequestBody RecordBorrowingRequest request) {
        return borrowingService.record(currentUser.getUserId(), request);
    }

    @PostMapping("/{borrowingId}/return")
    public ExternalBorrowingResponse markReturned(@AuthenticationPrincipal SecurityUser currentUser,
                                                  @PathVariable Long borrowingId) {
        return borrowingService.markReturned(currentUser.getUserId(), borrowingId);
    }

    @DeleteMapping("/{borrowingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal SecurityUser currentUser, @PathVariable Long borrowingId) {
        borrowingService.delete(currentUser.getUserId(), borrowingId);
    }

    @GetMapping
    public PageResponse<ExternalBorrowingResponse> list(@AuthenticationPrincipal SecurityUser currentUser,
                                                        @RequestParam(defaultValue = "0") @Min(0) int page,
                                                        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return borrowingService.list(currentUser.getUserId(), page, size);
    }
}
