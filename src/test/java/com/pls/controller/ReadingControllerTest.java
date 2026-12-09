package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.domain.enums.ReadingStatus;
import com.pls.dto.request.TrackBookRequest;
import com.pls.dto.response.BookResponse;
import com.pls.dto.response.PageResponse;
import com.pls.dto.response.ReadingEntryResponse;
import com.pls.dto.response.StatusChangeResponse;
import com.pls.exception.BusinessRuleException;
import com.pls.repository.UserRepository;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.ReadingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReadingController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class ReadingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReadingService readingService;

    @MockitoBean
    private UserRepository userRepository;

    private static final BookResponse DUNE =
            new BookResponse(1L, null, "Dune", "Frank Herbert", null, null, null, null, null);

    private static RequestPostProcessor anna() {
        User anna = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(anna, "id", 7L);
        return user(new SecurityUser(anna));
    }

    private static ReadingEntryResponse entry(ReadingStatus status, Integer rating) {
        return new ReadingEntryResponse(DUNE, status, rating, Instant.now());
    }

    @Test
    @DisplayName("PUT status -> 200 with the new status")
    void changeStatus() throws Exception {
        when(readingService.changeStatus(7L, 1L, ReadingStatus.CURRENTLY_READING))
                .thenReturn(entry(ReadingStatus.CURRENTLY_READING, null));

        mockMvc.perform(put("/api/v1/me/reading/1/status").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CURRENTLY_READING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CURRENTLY_READING"))
                .andExpect(jsonPath("$.book.title").value("Dune"));
    }

    @Test
    @DisplayName("PUT status with an unknown status name -> 400")
    void unknownStatusName() throws Exception {
        mockMvc.perform(put("/api/v1/me/reading/1/status").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"FINISHED\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(readingService);
    }

    @Test
    @DisplayName("a forbidden status change -> 409 with the reason")
    void forbiddenChange() throws Exception {
        when(readingService.changeStatus(7L, 1L, ReadingStatus.ON_HOLD))
                .thenThrow(new BusinessRuleException("The status cannot change from READ to ON_HOLD"));

        mockMvc.perform(put("/api/v1/me/reading/1/status").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ON_HOLD\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The status cannot change from READ to ON_HOLD"));
    }

    @Test
    @DisplayName("PUT rating 6 -> 400")
    void ratingOutOfRange() throws Exception {
        mockMvc.perform(put("/api/v1/me/reading/1/rating").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 6}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(readingService);
    }

    @Test
    @DisplayName("PUT rating 4 -> 200, DELETE rating -> 200")
    void rateAndRemove() throws Exception {
        when(readingService.rate(7L, 1L, 4)).thenReturn(entry(ReadingStatus.READ, 4));
        when(readingService.removeRating(7L, 1L)).thenReturn(entry(ReadingStatus.READ, null));

        mockMvc.perform(put("/api/v1/me/reading/1/rating").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4));
        mockMvc.perform(delete("/api/v1/me/reading/1/rating").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").doesNotExist());
    }

    @Test
    @DisplayName("GET list filtered by status, and GET history")
    void listAndHistory() throws Exception {
        when(readingService.list(7L, ReadingStatus.READ, 0, 20))
                .thenReturn(new PageResponse<>(List.of(entry(ReadingStatus.READ, 5)), 0, 20, 1, 1));
        when(readingService.history(7L, 1L)).thenReturn(List.of(
                new StatusChangeResponse(null, ReadingStatus.TO_READ, Instant.now()),
                new StatusChangeResponse(ReadingStatus.TO_READ, ReadingStatus.READ, Instant.now())));

        mockMvc.perform(get("/api/v1/me/reading").param("status", "READ").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].rating").value(5));
        mockMvc.perform(get("/api/v1/me/reading/1/history").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].previousStatus").value("TO_READ"))
                .andExpect(jsonPath("$[1].newStatus").value("READ"));
    }

    @Test
    @DisplayName("without login -> 401")
    void needsLogin() throws Exception {
        mockMvc.perform(get("/api/v1/me/reading"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST a book you do not own -> 201 with its first status")
    void trackNewBook() throws Exception {
        when(readingService.trackNewBook(7L, new TrackBookRequest(null, "Dune", "Frank Herbert", null, ReadingStatus.TO_READ)))
                .thenReturn(entry(ReadingStatus.TO_READ, null));

        mockMvc.perform(post("/api/v1/me/reading").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"status\": \"TO_READ\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.book.title").value("Dune"))
                .andExpect(jsonPath("$.status").value("TO_READ"));
    }

    @Test
    @DisplayName("POST without a title or with a wrong ISBN -> 400")
    void trackNewBookInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/me/reading").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\": \"123\", \"authors\": \"Frank Herbert\", \"status\": \"TO_READ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        verifyNoInteractions(readingService);
    }
}
