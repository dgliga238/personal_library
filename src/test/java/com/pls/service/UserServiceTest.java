package com.pls.service;

import com.pls.domain.entity.User;
import com.pls.dto.request.RegisterRequest;
import com.pls.dto.request.UpdateProfileRequest;
import com.pls.dto.response.UserProfileResponse;
import com.pls.exception.DuplicateResourceException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.OwnerViewFactory;
import com.pls.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    // A real factory (not a fake): it only converts objects, and the tests check its output.
    @Spy
    private OwnerViewFactory ownerViewFactory = new OwnerViewFactory();

    @InjectMocks
    private UserService userService;

    private final RegisterRequest validRequest =
            new RegisterRequest("anna", " anna@example.com ", "secret123");

    @Test
    @DisplayName("register stores a hashed password, never the plain one (FR-AUTH-03)")
    void registerHashesPassword() {
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserProfileResponse response = userService.register(validRequest);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("$2a$10$hashed", saved.getValue().getPasswordHash());
        assertEquals("anna@example.com", saved.getValue().getEmail());
        assertEquals("anna", response.username());
    }

    @Test
    @DisplayName("register rejects a username that exists in any letter case (FR-AUTH-02)")
    void registerRejectsDuplicateUsername() {
        when(userRepository.existsByUsernameIgnoreCase("anna")).thenReturn(true);

        DuplicateResourceException error =
                assertThrows(DuplicateResourceException.class, () -> userService.register(validRequest));

        assertEquals("Username is already taken", error.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register rejects an email that is already registered")
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("anna@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.register(validRequest));
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("getProfile of a missing user -> ResourceNotFoundException")
    void getProfileNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getProfile(99L));
    }

    @Test
    @DisplayName("updateProfile changes only the fields that are sent")
    void updateProfileChangesSentFields() {
        User anna = new User("anna", "anna@example.com", "hash");
        anna.setBio("Old bio");
        when(userRepository.findById(7L)).thenReturn(Optional.of(anna));

        UserProfileResponse response = userService.updateProfile(7L, new UpdateProfileRequest("  Anna M.  ", null));

        assertEquals("Anna M.", response.displayName());
        assertEquals("Old bio", response.bio());
    }

    @Test
    @DisplayName("updateProfile clears a field sent as blank")
    void updateProfileClearsBlankField() {
        User anna = new User("anna", "anna@example.com", "hash");
        anna.setBio("Old bio");
        when(userRepository.findById(7L)).thenReturn(Optional.of(anna));

        UserProfileResponse response = userService.updateProfile(7L, new UpdateProfileRequest(null, "   "));

        assertNull(response.bio());
    }
}
