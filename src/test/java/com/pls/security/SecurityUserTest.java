package com.pls.security;

import com.pls.domain.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityUserTest {

    @Test
    @DisplayName("adapts a User to Spring Security's UserDetails")
    void adaptsUser() {
        User user = new User("anna", "anna@example.com", "$2a$10$hash");
        ReflectionTestUtils.setField(user, "id", 7L);

        SecurityUser securityUser = new SecurityUser(user);

        assertEquals(7L, securityUser.getUserId());
        assertEquals("anna", securityUser.getUsername());
        assertEquals("$2a$10$hash", securityUser.getPassword());
        assertEquals("ROLE_USER", securityUser.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).findFirst().orElseThrow());
    }

    @Test
    @DisplayName("account is active: not expired, not locked, credentials valid, enabled")
    void accountIsActive() {
        SecurityUser securityUser = new SecurityUser(new User("anna", "anna@example.com", "hash"));

        assertTrue(securityUser.isAccountNonExpired());
        assertTrue(securityUser.isAccountNonLocked());
        assertTrue(securityUser.isCredentialsNonExpired());
        assertTrue(securityUser.isEnabled());
    }
}
