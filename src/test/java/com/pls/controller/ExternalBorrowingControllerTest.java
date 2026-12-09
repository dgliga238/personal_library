package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.domain.enums.LoanStatus;
import com.pls.dto.request.RecordBorrowingRequest;
import com.pls.dto.response.BookResponse;
import com.pls.dto.response.ExternalBorrowingResponse;
import com.pls.repository.UserRepository;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.ExternalBorrowingService;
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

import java.time.LocalDate;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ExternalBorrowingController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class ExternalBorrowingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExternalBorrowingService borrowingService;

    @MockitoBean
    private UserRepository userRepository;

    private static RequestPostProcessor anna() {
        User anna = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(anna, "id", 7L);
        return user(new SecurityUser(anna));
    }

    @Test
    @DisplayName("POST a book borrowed from Ion -> 201, with who lent it")
    void record() throws Exception {
        LocalDate today = LocalDate.now();
        when(borrowingService.record(7L, new RecordBorrowingRequest(null, "Dune", "Frank Herbert", null,
                "Ion", null, today, null)))
                .thenReturn(new ExternalBorrowingResponse(1L,
                        new BookResponse(1L, null, "Dune", "Frank Herbert", null, null, null, null, null),
                        "Ion", null, today, null, null, LoanStatus.ACTIVE));

        mockMvc.perform(post("/api/v1/me/borrowings").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"lenderName\": \"Ion\", "
                                + "\"borrowedOn\": \"" + today + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lenderName").value("Ion"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("without the lender's name -> 400")
    void lenderNameRequired() throws Exception {
        mockMvc.perform(post("/api/v1/me/borrowings").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"borrowedOn\": \"2026-12-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("lenderName"));
        verifyNoInteractions(borrowingService);
    }

    @Test
    @DisplayName("due date before the borrowing date, or borrowing date in the future -> 400")
    void wrongDates() throws Exception {
        mockMvc.perform(post("/api/v1/me/borrowings").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"lenderName\": \"Ion\", "
                                + "\"borrowedOn\": \"2026-12-05\", \"dueDate\": \"2026-12-01\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/me/borrowings").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"lenderName\": \"Ion\", "
                                + "\"borrowedOn\": \"2999-01-01\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(borrowingService);
    }

    @Test
    @DisplayName("without login -> 401")
    void needsLogin() throws Exception {
        mockMvc.perform(post("/api/v1/me/borrowings").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
