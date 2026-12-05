package com.pls.controller;

import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.dto.request.UpdateCopyRequest;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.PageResponse;
import com.pls.security.SecurityUser;
import com.pls.service.BookCopyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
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

@RestController
@RequestMapping("/api/v1/me/copies")
public class BookCopyController {

    private final BookCopyService bookCopyService;

    public BookCopyController(BookCopyService bookCopyService) {
        this.bookCopyService = bookCopyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookCopyResponse addCopy(@AuthenticationPrincipal SecurityUser currentUser,
                                    @Valid @RequestBody CreateCopyRequest request) {
        return bookCopyService.addCopy(currentUser.getUserId(), request);
    }

    // NFR-PERF-02: pages of 20 by default, at most 100.
    @GetMapping
    public PageResponse<CopyView> listCopies(
            @AuthenticationPrincipal SecurityUser currentUser,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "title") @Pattern(regexp = "title|author|dateAdded") String sort,
            @RequestParam(defaultValue = "asc") @Pattern(regexp = "asc|desc") String direction,
            CopySearchCriteria criteria) {
        return bookCopyService.listMyCopies(currentUser.getUserId(), criteria, page, size, sort, direction);
    }

    @GetMapping("/{copyId}")
    public BookCopyResponse getCopy(@AuthenticationPrincipal SecurityUser currentUser, @PathVariable Long copyId) {
        return bookCopyService.getCopy(currentUser.getUserId(), copyId);
    }

    @PutMapping("/{copyId}")
    public BookCopyResponse updateCopy(@AuthenticationPrincipal SecurityUser currentUser,
                                       @PathVariable Long copyId,
                                       @Valid @RequestBody UpdateCopyRequest request) {
        return bookCopyService.updateCopy(currentUser.getUserId(), copyId, request);
    }

    @DeleteMapping("/{copyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCopy(@AuthenticationPrincipal SecurityUser currentUser, @PathVariable Long copyId) {
        bookCopyService.deleteCopy(currentUser.getUserId(), copyId);
    }
}
