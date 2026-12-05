package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.domain.enums.LoanStatus;
import com.pls.dto.response.BookResponse;
import com.pls.dto.response.LoanResponse;
import com.pls.dto.response.PageResponse;
import com.pls.exception.BusinessRuleException;
import com.pls.repository.UserRepository;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.LoanService;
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
import java.util.List;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LoanController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class LoanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LoanService loanService;

    @MockitoBean
    private UserRepository userRepository;

    private static final LocalDate TODAY = LocalDate.now();

    private final LoanResponse loanToBob = new LoanResponse(5L, 42L,
            new BookResponse(1L, null, "Dune", "Frank Herbert", null, null, null, null, null),
            "anna", "bob", null, null, TODAY, TODAY.plusDays(14), null, LoanStatus.ACTIVE);

    private static RequestPostProcessor anna() {
        User anna = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(anna, "id", 7L);
        return user(new SecurityUser(anna));
    }

    private static String body(String borrowerPart, LocalDate loanDate, LocalDate dueDate) {
        return "{" + borrowerPart + ", \"loanDate\": \"" + loanDate + "\", \"dueDate\": \"" + dueDate + "\"}";
    }

    @Test
    @DisplayName("POST lends a copy -> 201 with the loan")
    void lend() throws Exception {
        when(loanService.lend(eq(7L), eq(42L), any())).thenReturn(loanToBob);

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"borrowerUsername\": \"bob\"", TODAY, TODAY.plusDays(14))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.borrowerUsername").value("bob"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("POST with both kinds of borrower, or a due date before the loan date -> 400")
    void lendValidation() throws Exception {
        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"borrowerUsername\": \"bob\", \"externalName\": \"Ion\"", TODAY, TODAY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("exactlyOneBorrower")));

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"externalDescription\": \"a friend\"", TODAY, TODAY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("exactlyOneBorrower")));

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"borrowerUsername\": \"bob\"", TODAY, TODAY.minusDays(1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("dueDateValid")));

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"borrowerUsername\": \"bob\"", TODAY.plusDays(1), TODAY.plusDays(5))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("loanDate")));

        verifyNoInteractions(loanService);
    }

    @Test
    @DisplayName("POST to a person without an account: a name alone is enough -> 201")
    void lendToNameOnly() throws Exception {
        when(loanService.lend(eq(7L), eq(42L), any())).thenReturn(loanToBob);

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"externalName\": \"Maria\"", TODAY, TODAY.plusDays(14))))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("POST on a copy that is already on loan -> 409")
    void lendCopyOnLoan() throws Exception {
        when(loanService.lend(eq(7L), eq(42L), any())).thenThrow(new BusinessRuleException("This copy is already on loan"));

        mockMvc.perform(post("/api/v1/me/copies/42/loans").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("\"borrowerUsername\": \"bob\"", TODAY, TODAY.plusDays(14))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This copy is already on loan"));
    }

    @Test
    @DisplayName("POST /loans/{id}/return -> 200; lent and borrowed lists are pages")
    void returnAndLists() throws Exception {
        when(loanService.returnLoan(7L, 5L)).thenReturn(loanToBob);
        when(loanService.listLent(7L, 0, 20)).thenReturn(new PageResponse<>(List.of(loanToBob), 0, 20, 1, 1));
        when(loanService.listBorrowed(7L, 0, 20)).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(post("/api/v1/me/loans/5/return").with(anna()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/me/loans/lent").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].book.title").value("Dune"));
        mockMvc.perform(get("/api/v1/me/loans/borrowed").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("without credentials -> 401")
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/v1/me/loans/lent"))
                .andExpect(status().isUnauthorized());
    }
}
