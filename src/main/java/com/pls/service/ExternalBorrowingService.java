package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.ExternalBorrowing;
import com.pls.dto.request.RecordBorrowingRequest;
import com.pls.dto.response.ExternalBorrowingResponse;
import com.pls.dto.response.PageResponse;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.ExternalBorrowingMapper;
import com.pls.repository.ExternalBorrowingRepository;
import com.pls.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Books you borrowed from people without an account. Completely separate from loans between users:
 * there is no copy and no lending user, only a name.
 */
@Service
public class ExternalBorrowingService {

    private final ExternalBorrowingRepository borrowingRepository;
    private final UserRepository userRepository;
    private final BookService bookService;

    public ExternalBorrowingService(ExternalBorrowingRepository borrowingRepository, UserRepository userRepository,
                                    BookService bookService) {
        this.borrowingRepository = borrowingRepository;
        this.userRepository = userRepository;
        this.bookService = bookService;
    }

    @Transactional
    public ExternalBorrowingResponse record(Long userId, RecordBorrowingRequest request) {
        Book book = bookService.findOrCreate(request);
        ExternalBorrowing borrowing = borrowingRepository.save(new ExternalBorrowing(
                userRepository.getReferenceById(userId),
                book,
                request.lenderName().trim(),
                blankToNull(request.lenderDescription()),
                request.borrowedOn(),
                request.dueDate()));
        return ExternalBorrowingMapper.toResponse(borrowing, LocalDate.now());
    }

    @Transactional
    public ExternalBorrowingResponse markReturned(Long userId, Long borrowingId) {
        ExternalBorrowing borrowing = findMine(userId, borrowingId);
        LocalDate today = LocalDate.now();
        borrowing.markReturned(today);
        return ExternalBorrowingMapper.toResponse(borrowing, today);
    }

    // For a record entered by mistake. Reading data for the book is kept, because it belongs to the book.
    @Transactional
    public void delete(Long userId, Long borrowingId) {
        borrowingRepository.delete(findMine(userId, borrowingId));
    }

    // Newest first.
    @Transactional(readOnly = true)
    public PageResponse<ExternalBorrowingResponse> list(Long userId, int page, int size) {
        LocalDate today = LocalDate.now();
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "borrowedOn").and(Sort.by(Sort.Direction.DESC, "id")));
        return PageResponse.of(borrowingRepository.findByBorrowerId(userId, pageable),
                borrowing -> ExternalBorrowingMapper.toResponse(borrowing, today));
    }

    private ExternalBorrowing findMine(Long userId, Long borrowingId) {
        return borrowingRepository.findByIdAndBorrowerId(borrowingId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowed book not found"));
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
