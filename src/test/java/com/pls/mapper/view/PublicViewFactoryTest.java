package com.pls.mapper.view;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.domain.enums.Availability;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.response.PublicCopyResponse;
import com.pls.dto.response.PublicProfileResponse;
import com.pls.repository.BookCopyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PublicViewFactoryTest {

    private final BookCopyRepository bookCopyRepository = mock(BookCopyRepository.class);
    private final PublicViewFactory factory = new PublicViewFactory(bookCopyRepository);

    private final User anna = new User("anna", "anna@example.com", "hash");
    private final Book dune = Book.builder().title("Dune").authors("Frank Herbert").build();

    @Test
    @DisplayName("the public copy view has the book and availability, but no private data")
    void publicCopyView() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        copy.setNote("gift from Ion");

        PublicCopyResponse view = factory.createCopyView(copy);

        assertThat(view.book().title()).isEqualTo("Dune");
        assertThat(view.availability()).isEqualTo(Availability.AVAILABLE);
        assertThat(Arrays.stream(PublicCopyResponse.class.getRecordComponents()).map(c -> c.getName()))
                .doesNotContain("note", "acquisitionDate", "lendable");
    }

    @Test
    @DisplayName("the public profile has the number of copies, but no email")
    void publicProfileView() {
        ReflectionTestUtils.setField(anna, "id", 7L);
        anna.setDisplayName("Anna");
        when(bookCopyRepository.countByOwnerId(7L)).thenReturn(12L);

        PublicProfileResponse view = factory.createProfileView(anna);

        assertThat(view.displayName()).isEqualTo("Anna");
        assertThat(view.copyCount()).isEqualTo(12L);
        assertThat(Arrays.stream(PublicProfileResponse.class.getRecordComponents()).map(c -> c.getName()))
                .doesNotContain("email");
    }

    @Test
    @DisplayName("availability: on loan wins, otherwise lendable decides")
    void availability() {
        BookCopy copy = new BookCopy(dune, anna, CopyCondition.GOOD);
        assertThat(copy.availability()).isEqualTo(Availability.AVAILABLE);

        copy.setLendable(false);
        assertThat(copy.availability()).isEqualTo(Availability.NOT_LENDABLE);

        ReflectionTestUtils.setField(copy, "onLoan", true);
        assertThat(copy.availability()).isEqualTo(Availability.ON_LOAN);
    }
}
