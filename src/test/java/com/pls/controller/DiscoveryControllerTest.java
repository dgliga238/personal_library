package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.domain.enums.Availability;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.response.BookResponse;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.PublicCopyResponse;
import com.pls.dto.response.PublicProfileResponse;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.UserRepository;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.DiscoveryFacade;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DiscoveryController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class DiscoveryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DiscoveryFacade discoveryFacade;

    @MockitoBean
    private UserRepository userRepository;

    private static final PublicProfileResponse BOB =
            new PublicProfileResponse("bob", "Bob", "I like sci-fi", Instant.now(), 3);

    private static RequestPostProcessor anna() {
        User anna = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(anna, "id", 7L);
        return user(new SecurityUser(anna));
    }

    @Test
    @DisplayName("GET /users?q=bo -> public profiles, without email")
    void searchUsers() throws Exception {
        when(discoveryFacade.searchUsers("bo", 0, 20)).thenReturn(new PageResponse<>(List.of(BOB), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/users").param("q", "bo").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("bob"))
                .andExpect(jsonPath("$.content[0].copyCount").value(3))
                .andExpect(jsonPath("$.content[0].email").doesNotExist());
    }

    @Test
    @DisplayName("GET /users without q -> 400")
    void searchNeedsText() throws Exception {
        mockMvc.perform(get("/api/v1/users").with(anna()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(discoveryFacade);
    }

    @Test
    @DisplayName("GET /users/{username} of an unknown user -> 404")
    void unknownProfile() throws Exception {
        when(discoveryFacade.getProfile("ghost")).thenThrow(new ResourceNotFoundException("User ghost not found"));

        mockMvc.perform(get("/api/v1/users/ghost").with(anna()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /users/{username}/copies -> books with availability, without notes")
    void browseLibrary() throws Exception {
        PublicCopyResponse dune = new PublicCopyResponse(3L,
                new BookResponse(1L, null, "Dune", "Frank Herbert", null, null, null, null, null),
                CopyCondition.GOOD, Availability.ON_LOAN);
        CopySearchCriteria criteria = new CopySearchCriteria("dune", null, null);
        when(discoveryFacade.browseLibrary("bob", criteria, 0, 20, "title", "asc"))
                .thenReturn(new PageResponse<>(List.of(dune), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/users/bob/copies").param("q", "dune").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].book.title").value("Dune"))
                .andExpect(jsonPath("$.content[0].availability").value("ON_LOAN"))
                .andExpect(jsonPath("$.content[0].note").doesNotExist());
    }

    @Test
    @DisplayName("without login -> 401")
    void needsLogin() throws Exception {
        mockMvc.perform(get("/api/v1/users/bob"))
                .andExpect(status().isUnauthorized());
    }
}
