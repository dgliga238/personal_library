package com.pls.service;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.request.CreateCopyRequest;
import com.pls.dto.request.UpdateCopyRequest;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.PageResponse;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.OwnerViewFactory;
import com.pls.repository.BookCopyRepository;
import com.pls.repository.LoanRepository;
import com.pls.repository.UserRepository;
import com.pls.service.search.CopyFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookCopyServiceTest {

    @Mock
    private BookCopyRepository bookCopyRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookService bookService;

    @Mock
    private LoanRepository loanRepository;

    @Spy
    private OwnerViewFactory ownerViewFactory = new OwnerViewFactory();

    private BookCopyService bookCopyService;

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    private final CopySearchCriteria noSearch = new CopySearchCriteria(null, null, null);

    @BeforeEach
    void setUp() {
        bookCopyService = new BookCopyService(bookCopyRepository, userRepository, bookService, ownerViewFactory, List.of(), loanRepository);
    }

    private static CreateCopyRequest createRequest(Boolean lendable) {
        return new CreateCopyRequest(null, "Dune", "Frank Herbert", null, null, null, null, null,
                CopyCondition.GOOD, LocalDate.of(2024, 5, 1), "  signed by a friend ", lendable);
    }

    @Test
    @DisplayName("addCopy links the copy to the book and the owner; new copies are lendable by default")
    void addCopyDefaultsToLendable() {
        when(bookService.findOrCreate(any(CreateCopyRequest.class))).thenReturn(dune);
        when(userRepository.getReferenceById(7L)).thenReturn(anna);
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookCopyResponse response = bookCopyService.addCopy(7L, createRequest(null));

        ArgumentCaptor<BookCopy> saved = ArgumentCaptor.forClass(BookCopy.class);
        verify(bookCopyRepository).save(saved.capture());
        assertEquals(anna, saved.getValue().getOwner());
        assertEquals(dune, saved.getValue().getBook());
        assertTrue(response.lendable());
        assertEquals("signed by a friend", response.note());
        assertEquals("Dune", response.book().title());
    }

    @Test
    @DisplayName("addCopy respects lendable = false")
    void addCopyNotLendable() {
        when(bookService.findOrCreate(any(CreateCopyRequest.class))).thenReturn(dune);
        when(userRepository.getReferenceById(7L)).thenReturn(anna);
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertFalse(bookCopyService.addCopy(7L, createRequest(false)).lendable());
    }

    @Test
    @DisplayName("another user's copy is 'not found'")
    void otherUsersCopyIsNotFound() {
        when(bookCopyRepository.findByIdAndOwnerId(42L, 8L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bookCopyService.getCopy(8L, 42L));
        assertThrows(ResourceNotFoundException.class,
                () -> bookCopyService.updateCopy(8L, 42L, new UpdateCopyRequest(CopyCondition.POOR, null, null, false)));
        assertThrows(ResourceNotFoundException.class, () -> bookCopyService.deleteCopy(8L, 42L));
        verify(bookCopyRepository, never()).delete(any(BookCopy.class));
    }

    @Test
    @DisplayName("updateCopy replaces the copy's own data; null clears optional fields")
    void updateCopy() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        copy.setNote("old note");
        copy.setAcquisitionDate(LocalDate.of(2020, 1, 1));
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(copy));

        BookCopyResponse response = bookCopyService.updateCopy(7L, 42L,
                new UpdateCopyRequest(CopyCondition.FAIR, null, null, false));

        assertEquals(CopyCondition.FAIR, response.condition());
        assertNull(response.note());
        assertNull(response.acquisitionDate());
        assertFalse(response.lendable());
    }

    @Test
    @DisplayName("a copy that is on loan cannot be deleted -> BusinessRuleException (409)")
    void deleteCopyOnLoan() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(copy));
        when(loanRepository.existsByCopyIdAndReturnDateIsNull(42L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> bookCopyService.deleteCopy(7L, 42L));
        verify(bookCopyRepository, never()).delete(any(BookCopy.class));
    }

    @Test
    @DisplayName("deleteCopy deletes the owner's copy")
    void deleteCopy() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        when(bookCopyRepository.findByIdAndOwnerId(42L, 7L)).thenReturn(Optional.of(copy));

        bookCopyService.deleteCopy(7L, 42L);

        verify(bookCopyRepository).delete(copy);
    }

    @Test
    @DisplayName("listMyCopies sorts by the requested field, with the id as tie-breaker")
    void listSortsByRequestedField() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        when(bookCopyRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(copy), invocation.getArgument(1), 1));

        PageResponse<CopyView> page = bookCopyService.listMyCopies(7L, noSearch, 0, 20, "author", "desc");

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(bookCopyRepository).findAll(any(Specification.class), pageable.capture());
        assertEquals(Sort.by(Sort.Direction.DESC, "book.authors").and(Sort.by("id")), pageable.getValue().getSort());
        assertEquals(1, page.totalElements());
        assertTrue(page.content().get(0) instanceof BookCopyResponse);
    }

    @Test
    @DisplayName("the search uses only the filters that are active (Strategy)")
    @SuppressWarnings("unchecked")
    void searchUsesOnlyActiveFilters() {
        CopyFilter activeFilter = mock(CopyFilter.class);
        CopyFilter inactiveFilter = mock(CopyFilter.class);
        CopySearchCriteria criteria = new CopySearchCriteria("dune", null, null);
        when(activeFilter.isActive(criteria)).thenReturn(true);
        when(activeFilter.toSpecification(criteria)).thenReturn((root, query, cb) -> null);
        when(inactiveFilter.isActive(criteria)).thenReturn(false);
        when(bookCopyRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(), invocation.getArgument(1), 0));
        BookCopyService service = new BookCopyService(bookCopyRepository, userRepository, bookService,
                ownerViewFactory, List.of(activeFilter, inactiveFilter), loanRepository);

        service.listMyCopies(7L, criteria, 0, 20, "title", "asc");

        verify(activeFilter).toSpecification(criteria);
        verify(inactiveFilter, never()).toSpecification(any());
    }
}
