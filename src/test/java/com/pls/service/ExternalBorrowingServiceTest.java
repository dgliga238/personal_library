package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.ExternalBorrowing;
import com.pls.domain.entity.User;
import com.pls.domain.enums.LoanStatus;
import com.pls.dto.request.RecordBorrowingRequest;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.ExternalBorrowingRepository;
import com.pls.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExternalBorrowingServiceTest {

    private final ExternalBorrowingRepository repository = mock(ExternalBorrowingRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final BookService bookService = mock(BookService.class);
    private final ExternalBorrowingService service =
            new ExternalBorrowingService(repository, userRepository, bookService);

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    @Test
    @DisplayName("record: the book is found or created, and the lender's name is saved (trimmed, blank description -> none)")
    void record() {
        RecordBorrowingRequest request = new RecordBorrowingRequest(null, "Dune", "Frank Herbert", null,
                "  Ion ", " ", LocalDate.now(), null);
        when(bookService.findOrCreate(request)).thenReturn(dune);
        when(userRepository.getReferenceById(7L)).thenReturn(anna);
        when(repository.save(any(ExternalBorrowing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.record(7L, request);

        ArgumentCaptor<ExternalBorrowing> saved = ArgumentCaptor.forClass(ExternalBorrowing.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getLenderName()).isEqualTo("Ion");
        assertThat(saved.getValue().getLenderDescription()).isNull();
        assertThat(response.book().title()).isEqualTo("Dune");
        assertThat(response.status()).isEqualTo(LoanStatus.ACTIVE);
    }

    @Test
    @DisplayName("someone else's record -> not found, nothing is deleted")
    void notMine() {
        when(repository.findByIdAndBorrowerId(5L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(7L, 5L)).isInstanceOf(ResourceNotFoundException.class);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("mark returned sets today's date")
    void markReturned() {
        ExternalBorrowing borrowing = new ExternalBorrowing(anna, dune, "Ion", null, LocalDate.now(), null);
        when(repository.findByIdAndBorrowerId(5L, 7L)).thenReturn(Optional.of(borrowing));

        var response = service.markReturned(7L, 5L);

        assertThat(response.returnedOn()).isEqualTo(LocalDate.now());
        assertThat(response.status()).isEqualTo(LoanStatus.RETURNED);
    }
}
