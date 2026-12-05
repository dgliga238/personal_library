package com.pls.service;

import com.pls.domain.entity.User;
import com.pls.domain.enums.LibraryVisibility;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.response.CopyView;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.ProfileView;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.PublicViewFactory;
import com.pls.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Facade pattern: one simple entry point for exploring other users' libraries.
 * Behind it, several parts work together - finding the user, checking that the library is visible,
 * reusing the library search from BookCopyService and turning everything into public views.
 * The controller only talks to this class and does not need to know about any of them.
 */
@Service
public class DiscoveryFacade {

    private final UserRepository userRepository;
    private final BookCopyService bookCopyService;
    private final PublicViewFactory publicViewFactory;

    public DiscoveryFacade(UserRepository userRepository, BookCopyService bookCopyService,
                           PublicViewFactory publicViewFactory) {
        this.userRepository = userRepository;
        this.bookCopyService = bookCopyService;
        this.publicViewFactory = publicViewFactory;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProfileView> searchUsers(String usernamePart, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by("username"));
        return PageResponse.of(
                userRepository.findByUsernameContainingIgnoreCaseAndLibraryVisibility(
                        usernamePart.trim(), LibraryVisibility.PUBLIC, pageRequest),
                publicViewFactory::createProfileView);
    }

    @Transactional(readOnly = true)
    public ProfileView getProfile(String username) {
        return publicViewFactory.createProfileView(findVisibleUser(username));
    }

    // The same search and sorting as in your own library, but with the public view of each copy.
    @Transactional(readOnly = true)
    public PageResponse<CopyView> browseLibrary(String username, CopySearchCriteria criteria,
                                                int page, int size, String sort, String direction) {
        User owner = findVisibleUser(username);
        return bookCopyService.listCopies(owner.getId(), criteria, page, size, sort, direction, publicViewFactory);
    }

    // A private library looks exactly like a user that does not exist.
    private User findVisibleUser(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .filter(user -> user.getLibraryVisibility() == LibraryVisibility.PUBLIC)
                .orElseThrow(() -> new ResourceNotFoundException("User " + username + " not found"));
    }
}
