package com.pls.mapper.view;

import com.pls.domain.entity.Book;
import com.pls.domain.entity.BookCopy;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.ProfileView;
import com.pls.dto.response.UserProfileResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnerViewFactoryTest {

    private final LibraryViewFactory factory = new OwnerViewFactory();

    @Test
    @DisplayName("creates the owner's copy view with private data (copy note)")
    void ownerCopyView() {
        User anna = new User("anna", "anna@example.com", "hash");
        BookCopy copy = new BookCopy(Book.builder().title("Dune").authors("Frank Herbert").build(), anna, CopyCondition.NEW);
        copy.setNote("gift from Ion");

        CopyView view = factory.createCopyView(copy);

        BookCopyResponse ownerView = assertInstanceOf(BookCopyResponse.class, view);
        assertEquals("gift from Ion", ownerView.note());
        assertEquals("Dune", ownerView.book().title());
        assertEquals(CopyCondition.NEW, ownerView.condition());
        assertTrue(ownerView.lendable());
    }

    @Test
    @DisplayName("creates the owner's profile view with the email")
    void ownerProfileView() {
        User anna = new User("anna", "anna@example.com", "hash");
        anna.setDisplayName("Anna");

        ProfileView view = factory.createProfileView(anna);

        UserProfileResponse ownerView = assertInstanceOf(UserProfileResponse.class, view);
        assertEquals("anna@example.com", ownerView.email());
        assertEquals("Anna", ownerView.displayName());
    }
}
