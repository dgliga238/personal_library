package com.pls.security;

import com.pls.domain.entity.User;
import com.pls.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlsUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PlsUserDetailsService service;

    private final User anna = new User("anna", "anna@example.com", "hash");

    @Test
    @DisplayName("finds the user by username")
    void loadsByUsername() {
        when(userRepository.findByUsernameIgnoreCase("ANNA")).thenReturn(Optional.of(anna));

        UserDetails details = service.loadUserByUsername("ANNA");

        assertEquals("anna", details.getUsername());
        verify(userRepository, never()).findByEmailIgnoreCase(anyString());
    }

    @Test
    @DisplayName("finds the user by email when the login contains '@' (FR-AUTH-04)")
    void loadsByEmail() {
        when(userRepository.findByEmailIgnoreCase("Anna@Example.com")).thenReturn(Optional.of(anna));

        UserDetails details = service.loadUserByUsername("Anna@Example.com");

        assertEquals("anna", details.getUsername());
        verify(userRepository, never()).findByUsernameIgnoreCase(anyString());
    }

    @Test
    @DisplayName("unknown login -> UsernameNotFoundException")
    void unknownUser() {
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("ghost"));
    }
}
