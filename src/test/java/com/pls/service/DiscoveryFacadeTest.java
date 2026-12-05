package com.pls.service;

import com.pls.domain.entity.User;
import com.pls.domain.enums.LibraryVisibility;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.PublicViewFactory;
import com.pls.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DiscoveryFacadeTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final BookCopyService bookCopyService = mock(BookCopyService.class);
    private final PublicViewFactory publicViewFactory = mock(PublicViewFactory.class);
    private final DiscoveryFacade facade = new DiscoveryFacade(userRepository, bookCopyService, publicViewFactory);

    private final CopySearchCriteria noFilters = new CopySearchCriteria(null, null, null);

    @Test
    @DisplayName("browsing a library reuses the library search with the PUBLIC view factory")
    void browseUsesPublicFactory() {
        User bob = new User("bob", "bob@example.com", "hash");
        ReflectionTestUtils.setField(bob, "id", 9L);
        when(userRepository.findByUsernameIgnoreCase("Bob")).thenReturn(Optional.of(bob));

        facade.browseLibrary("Bob", noFilters, 0, 20, "title", "asc");

        verify(bookCopyService).listCopies(9L, noFilters, 0, 20, "title", "asc", publicViewFactory);
    }

    @Test
    @DisplayName("an unknown user -> not found, and nothing else is asked")
    void unknownUser() {
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> facade.browseLibrary("ghost", noFilters, 0, 20, "title", "asc"))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(bookCopyService);
    }

    @Test
    @DisplayName("a private library looks like a user that does not exist")
    void privateLibrary() {
        User carol = new User("carol", "carol@example.com", "hash");
        carol.setLibraryVisibility(LibraryVisibility.PRIVATE);
        when(userRepository.findByUsernameIgnoreCase("carol")).thenReturn(Optional.of(carol));

        assertThatThrownBy(() -> facade.getProfile("carol")).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(publicViewFactory);
    }
}
