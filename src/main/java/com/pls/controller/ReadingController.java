package com.pls.controller;

import com.pls.domain.enums.ReadingStatus;
import com.pls.dto.request.ChangeStatusRequest;
import com.pls.dto.request.RateRequest;
import com.pls.dto.request.TrackBookRequest;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.ReadingEntryResponse;
import com.pls.dto.response.StatusChangeResponse;
import com.pls.security.SecurityUser;
import com.pls.service.ReadingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me/reading")
public class ReadingController {

    private final ReadingService readingService;

    public ReadingController(ReadingService readingService) {
        this.readingService = readingService;
    }

    // Track a book that is not in your library (title and author, optionally an ISBN).
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReadingEntryResponse trackNewBook(@AuthenticationPrincipal SecurityUser currentUser,
                                             @Valid @RequestBody TrackBookRequest request) {
        return readingService.trackNewBook(currentUser.getUserId(), request);
    }

    @PutMapping("/{bookId}/status")
    public ReadingEntryResponse changeStatus(@AuthenticationPrincipal SecurityUser currentUser,
                                             @PathVariable Long bookId,
                                             @Valid @RequestBody ChangeStatusRequest request) {
        return readingService.changeStatus(currentUser.getUserId(), bookId, request.status());
    }

    @PutMapping("/{bookId}/rating")
    public ReadingEntryResponse rate(@AuthenticationPrincipal SecurityUser currentUser,
                                     @PathVariable Long bookId,
                                     @Valid @RequestBody RateRequest request) {
        return readingService.rate(currentUser.getUserId(), bookId, request.rating());
    }

    @DeleteMapping("/{bookId}/rating")
    public ReadingEntryResponse removeRating(@AuthenticationPrincipal SecurityUser currentUser,
                                             @PathVariable Long bookId) {
        return readingService.removeRating(currentUser.getUserId(), bookId);
    }

    @GetMapping
    public PageResponse<ReadingEntryResponse> list(@AuthenticationPrincipal SecurityUser currentUser,
                                                   @RequestParam(required = false) ReadingStatus status,
                                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return readingService.list(currentUser.getUserId(), status, page, size);
    }

    @GetMapping("/{bookId}/history")
    public List<StatusChangeResponse> history(@AuthenticationPrincipal SecurityUser currentUser,
                                              @PathVariable Long bookId) {
        return readingService.history(currentUser.getUserId(), bookId);
    }
}
