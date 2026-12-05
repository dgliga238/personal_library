package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.enums.ReadingStatus;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.ReadingEntryResponse;
import com.pls.dto.response.StatusChangeResponse;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.ReadingMapper;
import com.pls.repository.BookRepository;
import com.pls.repository.ReadingEntryRepository;
import com.pls.repository.ReadingStatusChangeRepository;
import com.pls.repository.UserRepository;
import com.pls.service.observer.ReadingStatusPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReadingService {

    private final ReadingEntryRepository entryRepository;
    private final ReadingStatusChangeRepository changeRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final ReadingStatusPublisher publisher;

    public ReadingService(ReadingEntryRepository entryRepository, ReadingStatusChangeRepository changeRepository,
                          BookRepository bookRepository, UserRepository userRepository,
                          ReadingStatusPublisher publisher) {
        this.entryRepository = entryRepository;
        this.changeRepository = changeRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
        this.publisher = publisher;
    }

    // The first status creates the entry; later ones change it. The rules are checked by the status itself (State).
    @Transactional
    public ReadingEntryResponse changeStatus(Long userId, Long bookId, ReadingStatus newStatus) {
        ReadingEntry entry = entryRepository.findByUserIdAndBookId(userId, bookId).orElse(null);
        ReadingStatus previousStatus = null;
        if (entry == null) {
            Book book = bookRepository.findById(bookId)
                    .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
            entry = entryRepository.save(ReadingEntry.start(userRepository.getReferenceById(userId), book, newStatus));
        } else {
            previousStatus = entry.getStatus();
            entry.changeStatus(newStatus);
        }
        // The service does not know who reacts to the change (Observer).
        publisher.statusChanged(entry, previousStatus, newStatus);
        return ReadingMapper.toResponse(entry);
    }

    @Transactional
    public ReadingEntryResponse rate(Long userId, Long bookId, int stars) {
        ReadingEntry entry = findEntry(userId, bookId);
        entry.rate(stars);
        return ReadingMapper.toResponse(entry);
    }

    @Transactional
    public ReadingEntryResponse removeRating(Long userId, Long bookId) {
        ReadingEntry entry = findEntry(userId, bookId);
        entry.removeRating();
        return ReadingMapper.toResponse(entry);
    }

    // All my books with a reading status, or only those with the given status. Last changed first.
    @Transactional(readOnly = true)
    public PageResponse<ReadingEntryResponse> list(Long userId, ReadingStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "updatedAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<ReadingEntry> entries = status == null
                ? entryRepository.findByUserId(userId, pageable)
                : entryRepository.findByUserIdAndStatus(userId, status, pageable);
        return PageResponse.of(entries, ReadingMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<StatusChangeResponse> history(Long userId, Long bookId) {
        ReadingEntry entry = findEntry(userId, bookId);
        return changeRepository.findByReadingEntryIdOrderByChangedAtAscIdAsc(entry.getId()).stream()
                .map(ReadingMapper::toResponse)
                .toList();
    }

    private ReadingEntry findEntry(Long userId, Long bookId) {
        return entryRepository.findByUserIdAndBookId(userId, bookId)
                .orElseThrow(() -> new ResourceNotFoundException("This book has no reading status yet"));
    }
}
