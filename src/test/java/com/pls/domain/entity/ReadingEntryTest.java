package com.pls.domain.entity;

import com.pls.domain.enums.ReadingStatus;
import com.pls.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReadingEntryTest {

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    @Test
    @DisplayName("a book cannot start as ON_HOLD")
    void wrongFirstStatus() {
        assertThatThrownBy(() -> ReadingEntry.start(anna, dune, ReadingStatus.ON_HOLD))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    @DisplayName("an allowed change updates the status")
    void allowedChange() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.TO_READ);

        entry.changeStatus(ReadingStatus.CURRENTLY_READING);

        assertThat(entry.getStatus()).isEqualTo(ReadingStatus.CURRENTLY_READING);
    }

    @Test
    @DisplayName("a forbidden change is refused and the status stays the same")
    void forbiddenChange() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.READ);

        assertThatThrownBy(() -> entry.changeStatus(ReadingStatus.ON_HOLD))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("The status cannot change from READ to ON_HOLD");
        assertThat(entry.getStatus()).isEqualTo(ReadingStatus.READ);
    }

    @Test
    @DisplayName("a book cannot be rated while it is TO_READ")
    void noRatingWhileToRead() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.TO_READ);

        assertThatThrownBy(() -> entry.rate(5)).isInstanceOf(BusinessRuleException.class);
        assertThat(entry.getRating()).isNull();
    }

    @Test
    @DisplayName("a rated book cannot go back to TO_READ until the rating is removed")
    void ratedBookBackToToRead() {
        ReadingEntry entry = ReadingEntry.start(anna, dune, ReadingStatus.READ);
        entry.rate(4);

        assertThatThrownBy(() -> entry.changeStatus(ReadingStatus.TO_READ))
                .isInstanceOf(BusinessRuleException.class);

        entry.removeRating();
        entry.changeStatus(ReadingStatus.TO_READ);
        assertThat(entry.getStatus()).isEqualTo(ReadingStatus.TO_READ);
    }
}
