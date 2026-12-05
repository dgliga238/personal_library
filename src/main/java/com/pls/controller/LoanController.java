package com.pls.controller;

import com.pls.dto.request.LendRequest;
import com.pls.dto.response.LoanResponse;
import com.pls.dto.response.PageResponse;
import com.pls.security.SecurityUser;
import com.pls.service.LoanService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping("/copies/{copyId}/loans")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse lend(@AuthenticationPrincipal SecurityUser currentUser,
                             @PathVariable Long copyId,
                             @Valid @RequestBody LendRequest request) {
        return loanService.lend(currentUser.getUserId(), copyId, request);
    }

    @PostMapping("/loans/{loanId}/return")
    public LoanResponse returnLoan(@AuthenticationPrincipal SecurityUser currentUser, @PathVariable Long loanId) {
        return loanService.returnLoan(currentUser.getUserId(), loanId);
    }

    @GetMapping("/loans/lent")
    public PageResponse<LoanResponse> listLent(@AuthenticationPrincipal SecurityUser currentUser,
                                               @RequestParam(defaultValue = "0") @Min(0) int page,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return loanService.listLent(currentUser.getUserId(), page, size);
    }

    @GetMapping("/loans/borrowed")
    public PageResponse<LoanResponse> listBorrowed(@AuthenticationPrincipal SecurityUser currentUser,
                                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return loanService.listBorrowed(currentUser.getUserId(), page, size);
    }
}
