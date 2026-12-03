package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.dto.request.UpdateProfileRequest;
import com.pls.dto.response.UserProfileResponse;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.repository.UserRepository;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Optional;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web tests with the real security chain (SecurityConfig, PlsUserDetailsService, BCrypt, SecurityUser).
 * Only UserService and the database access (UserRepository) are mocked, so no database is needed.
 */
@WebMvcTest(controllers = {AuthController.class, ProfileController.class})
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class AuthAndProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    private final UserProfileResponse annaProfile = new UserProfileResponse(
            "anna", "anna@example.com", null, null, Instant.parse("2026-12-03T10:00:00Z"));

    private User annaWithPassword(String rawPassword) {
        User anna = new User("anna", "anna@example.com", passwordEncoder.encode(rawPassword));
        ReflectionTestUtils.setField(anna, "id", 7L);
        return anna;
    }

    @Test
    @DisplayName("register works without credentials -> 201, no password in the response (AC-01)")
    void registerIsPublic() throws Exception {
        when(userService.register(any())).thenReturn(annaProfile);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"anna\",\"email\":\"anna@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("anna"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("register with invalid data -> 400 with one entry per invalid field")
    void registerValidation() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"a b\",\"email\":\"not-an-email\",\"password\":\"onlyletters\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", containsInAnyOrder("username", "email", "password")));

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("no credentials -> 401 in ApiError format, without browser login popup (AC-03)")
    void meRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/me"));
    }

    @Test
    @DisplayName("wrong password -> 401")
    void wrongPassword() throws Exception {
        when(userRepository.findByUsernameIgnoreCase("anna")).thenReturn(Optional.of(annaWithPassword("secret123")));

        mockMvc.perform(post("/api/v1/auth/login").with(httpBasic("anna", "wrong-password1")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    @DisplayName("login with correct credentials -> 200 with the own profile (UC-02)")
    void loginWithCorrectCredentials() throws Exception {
        when(userRepository.findByUsernameIgnoreCase("anna")).thenReturn(Optional.of(annaWithPassword("secret123")));
        when(userService.getProfile(7L)).thenReturn(annaProfile);

        mockMvc.perform(post("/api/v1/auth/login").with(httpBasic("anna", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("anna"))
                .andExpect(jsonPath("$.email").value("anna@example.com"));
    }

    @Test
    @DisplayName("login with email instead of username -> 200 (FR-AUTH-04)")
    void loginWithEmail() throws Exception {
        when(userRepository.findByEmailIgnoreCase("anna@example.com")).thenReturn(Optional.of(annaWithPassword("secret123")));
        when(userService.getProfile(7L)).thenReturn(annaProfile);

        mockMvc.perform(post("/api/v1/auth/login").with(httpBasic("anna@example.com", "secret123")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("unknown user -> 401 (same answer as a wrong password)")
    void unknownUser() throws Exception {
        when(userRepository.findByUsernameIgnoreCase("ghost")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/auth/login").with(httpBasic("ghost", "secret123")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /me returns the profile of the logged-in user (FR-PROF-01)")
    void getOwnProfile() throws Exception {
        when(userService.getProfile(7L)).thenReturn(annaProfile);

        mockMvc.perform(get("/api/v1/me").with(user(new SecurityUser(annaWithPassword("secret123")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberSince").value("2026-12-03T10:00:00Z"));
    }

    @Test
    @DisplayName("PATCH /me passes the changes for the logged-in user to the service (FR-PROF-02)")
    void updateOwnProfile() throws Exception {
        when(userService.updateProfile(eq(7L), any())).thenReturn(annaProfile);

        mockMvc.perform(patch("/api/v1/me").with(user(new SecurityUser(annaWithPassword("secret123"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Anna M.\"}"))
                .andExpect(status().isOk());

        verify(userService).updateProfile(7L, new UpdateProfileRequest("Anna M.", null));
    }

    @Test
    @DisplayName("PATCH /me with a too long bio -> 400")
    void updateProfileValidation() throws Exception {
        mockMvc.perform(patch("/api/v1/me").with(user(new SecurityUser(annaWithPassword("secret123"))))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("bio"));
    }

    @Test
    @DisplayName("passwords are hashed with BCrypt, cost 10 (NFR-SEC-01)")
    void bcryptCostTen() {
        String hash = passwordEncoder.encode("secret123");

        assertTrue(hash.startsWith("$2a$10$"), hash);
        assertTrue(passwordEncoder.matches("secret123", hash));
    }

    @Test
    @DisplayName("an unknown address without credentials -> 401, not 404 (nothing is revealed to strangers)")
    void unknownAddressWithoutCredentials() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", startsWith("Authentication required")));
    }
}
