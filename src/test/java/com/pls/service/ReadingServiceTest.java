package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.ReadingEntry;
import com.pls.domain.entity.User;
import com.pls.domain.enums.ReadingStatus;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.BookRepository;
import com.pls.repository.ReadingEntryRepository;
import com.pls.repository.ReadingStatusChangeRepository;
import com.pls.repository.UserRepository;
import com.pls.service.observer.ReadingStatusPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReadingServiceTest {

    private final ReadingEntryRepository entryRepository = mock(ReadingEntryRepository.class);
    private final BookRepository bookRepository = mock(BookRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ReadingStatusPublisher publisher = mock(ReadingStatusPublisher.class);
    private final ReadingService readingService = new ReadingService(entryRepository,
            mock(ReadingStatusChangeRepository.class), bookRepository, userRepository, publisher);

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    @Test
    @DisplayName("the first status creates the entry and tells the observers (previous status null)")
    void firstStatus() {
        when(entryRepository.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.empty());
        when(bookRepository.findById(1L)).thenReturn(Optional.of(dune));
        when(userRepository.getReferenceById(7L)).thenReturn(anna);
        when(entryRepository.save(any(ReadingEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = readingService.changeStatus(7L, 1L, ReadingStatus.TO_READ);

        assertThat(response.status()).isEqualTo(ReadingStatus.TO_READ);
        verify(publisher).statusChanged(any(ReadingEntry.class), isNull(), eq(ReadingStatus.TO_READ));
    }

    @Test
    @DisplayName("a later change passes the old and the new status to the observers")
    void laterChange() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.TO_READ);
        when(entryRepository.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.of(entry));

        readingService.changeStatus(7L, 1L, ReadingStatus.CURRENTLY_READING);

        verify(publisher).statusChanged(entry, ReadingStatus.TO_READ, ReadingStatus.CURRENTLY_READING);
    }

    @Test
    @DisplayName("a forbidden change is refused and nobody is notified")
    void forbiddenChange() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.READ);
        when(entryRepository.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.of(entry));

        assertThatThrownBy(() -> readingService.changeStatus(7L, 1L, ReadingStatus.ABANDONED))
                .isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(publisher);
    }

    @Test
    @DisplayName("an unknown book -> not found")
    void unknownBook() {
        when(entryRepository.findByUserIdAndBookId(7L, 99L)).thenReturn(Optional.empty());
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readingService.changeStatus(7L, 99L, ReadingStatus.TO_READ))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(publisher);
    }

    @Test
    @DisplayName("rating a book without a reading status -> not found")
    void rateWithoutEntry() {
        when(entryRepository.findByUserIdAndBookId(7L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readingService.rate(7L, 1L, 5))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
