package com.pls.service.loan;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.Loan;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.LendRequest;
import com.pls.exception.BusinessRuleException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LoanFactoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 5);

    private final UserRepository userRepository = mock(UserRepository.class);
    private final User anna = user("anna", 7L);
    private final User bob = user("bob", 8L);
    private final BookCopy annasDune =
            new BookCopy(Book.builder().title("Dune").authors("Frank Herbert").build(), anna, CopyCondition.GOOD);

    private static User user(String username, long id) {
        User user = new User(username, username + "@example.com", "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    @Test
    @DisplayName("RegisteredUserLoanFactory creates a loan to the user with that username")
    void loanToRegisteredUser() {
        when(userRepository.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(bob));
        LoanFactory factory = new RegisteredUserLoanFactory(userRepository);

        Loan loan = factory.createLoan(annasDune, new LendRequest("bob", null, null, TODAY, TODAY.plusDays(14)));

        assertEquals("bob", loan.getBorrower().getUsername());
        assertNull(loan.getExternalBorrowerName());
        assertEquals(TODAY.plusDays(14), loan.getDueDate());
    }

    @Test
    @DisplayName("RegisteredUserLoanFactory: unknown username -> 404, lending to yourself -> 409")
    void registeredUserRules() {
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());
        when(userRepository.findByUsernameIgnoreCase("anna")).thenReturn(Optional.of(anna));
        LoanFactory factory = new RegisteredUserLoanFactory(userRepository);

        assertThrows(ResourceNotFoundException.class, () -> factory.createLoan(annasDune,
                new LendRequest("ghost", null, null, TODAY, TODAY)));
        assertThrows(BusinessRuleException.class, () -> factory.createLoan(annasDune,
                new LendRequest("anna", null, null, TODAY, TODAY)));
    }

    @Test
    @DisplayName("ExternalPersonLoanFactory creates a loan with name and description, no user")
    void loanToExternalPerson() {
        LoanFactory factory = new ExternalPersonLoanFactory();

        Loan loan = factory.createLoan(annasDune,
                new LendRequest(null, " Ion ", "colleague from work", TODAY, TODAY.plusDays(7)));

        assertNull(loan.getBorrower());
        assertEquals("Ion", loan.getExternalBorrowerName());
        assertEquals("colleague from work", loan.getExternalBorrowerDescription());
    }

    @Test
    @DisplayName("ExternalPersonLoanFactory: a name alone is enough")
    void loanToExternalPersonWithNameOnly() {
        Loan loan = new ExternalPersonLoanFactory().createLoan(annasDune,
                new LendRequest(null, "Maria", null, TODAY, TODAY.plusDays(7)));

        assertEquals("Maria", loan.getExternalBorrowerName());
        assertNull(loan.getExternalBorrowerDescription());
    }
}
