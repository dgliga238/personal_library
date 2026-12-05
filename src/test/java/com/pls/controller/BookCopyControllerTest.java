package com.pls.controller;

import com.pls.config.SecurityConfig;
import com.pls.domain.entity.User;
import com.pls.domain.enums.CopyCondition;
import com.pls.dto.request.CopySearchCriteria;
import com.pls.dto.request.UpdateCopyRequest;
import com.pls.dto.response.BookCopyResponse;
import com.pls.dto.response.BookResponse;
import com.pls.dto.response.PageResponse;
import com.pls.exception.ResourceNotFoundException;
import com.pls.repository.UserRepository;
import com.pls.security.JsonAuthenticationEntryPoint;
import com.pls.security.PlsUserDetailsService;
import com.pls.security.SecurityUser;
import com.pls.service.BookCopyService;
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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BookCopyController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class, PlsUserDetailsService.class})
class BookCopyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    @MockitoBean
    private UserRepository userRepository;

    private final BookCopyResponse duneCopy = new BookCopyResponse(42L,
            new BookResponse(1L, "9780441013593", "Dune", "Frank Herbert", null, 1965, "Science fiction", null, 412),
            CopyCondition.GOOD, null, "gift", true, Instant.parse("2026-12-03T10:00:00Z"));

    private static RequestPostProcessor anna() {
        User anna = new User("anna", "anna@example.com", "hash");
        ReflectionTestUtils.setField(anna, "id", 7L);
        return user(new SecurityUser(anna));
    }

    @Test
    @DisplayName("POST adds a copy -> 201 with the owner's view")
    void addCopy() throws Exception {
        when(bookCopyService.addCopy(any(), any())).thenReturn(duneCopy);

        mockMvc.perform(post("/api/v1/me/copies").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn": "978-0-441-01359-3", "title": "Dune", "authors": "Frank Herbert",
                                 "condition": "GOOD"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.book.title").value("Dune"))
                .andExpect(jsonPath("$.note").value("gift"));
    }

    @Test
    @DisplayName("POST with missing title/authors/condition and a wrong ISBN -> 400 listing every field")
    void addCopyValidation() throws Exception {
        mockMvc.perform(post("/api/v1/me/copies").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isbn\": \"9780441013594\", \"title\": \" \", \"pageCount\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field",
                        containsInAnyOrder("isbn", "title", "authors", "condition", "pageCount")))
                .andExpect(jsonPath("$.fieldErrors[*].message", hasItem("must be a valid ISBN-10 or ISBN-13")));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    @DisplayName("POST with an unknown condition value -> 400 naming the field")
    void addCopyUnknownCondition() throws Exception {
        mockMvc.perform(post("/api/v1/me/copies").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Frank Herbert\", \"condition\": \"EXCELLENT\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("condition"));
    }

    @Test
    @DisplayName("GET lists the library as a page")
    void listCopies() throws Exception {
        when(bookCopyService.listMyCopies(7L, new CopySearchCriteria(null, null, null), 0, 20, "title", "asc"))
                .thenReturn(new PageResponse<>(List.of(duneCopy), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/me/copies").with(anna()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].book.title").value("Dune"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    @DisplayName("GET with ?q=&genre=&lendable= passes the search to the service")
    void searchParameters() throws Exception {
        CopySearchCriteria criteria = new CopySearchCriteria("dune", "Science fiction", true);
        when(bookCopyService.listMyCopies(7L, criteria, 0, 20, "title", "asc"))
                .thenReturn(new PageResponse<>(List.of(duneCopy), 0, 20, 1, 1));

        mockMvc.perform(get("/api/v1/me/copies").with(anna())
                        .param("q", "dune").param("genre", "Science fiction").param("lendable", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].book.title").value("Dune"));
    }

    @Test
    @DisplayName("GET with lendable=maybe -> 400 naming the field")
    void searchWrongLendable() throws Exception {
        mockMvc.perform(get("/api/v1/me/copies").with(anna()).param("lendable", "maybe"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("lendable"));
    }

    @Test
    @DisplayName("GET with page size above 100 or an unknown sort -> 400 (NFR-PERF-02)")
    void listCopiesValidation() throws Exception {
        mockMvc.perform(get("/api/v1/me/copies").param("size", "500").with(anna()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
        mockMvc.perform(get("/api/v1/me/copies").param("sort", "price").with(anna()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("sort"));

        verify(bookCopyService, org.mockito.Mockito.never()).listMyCopies(any(), any(), anyInt(), anyInt(), anyString(), anyString());
    }

    @Test
    @DisplayName("GET a copy that is not yours -> 404 (AC-05)")
    void getOtherUsersCopy() throws Exception {
        when(bookCopyService.getCopy(7L, 99L)).thenThrow(new ResourceNotFoundException("Book copy 99 not found"));

        mockMvc.perform(get("/api/v1/me/copies/99").with(anna()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Book copy 99 not found"));
    }

    @Test
    @DisplayName("PUT updates the copy's own data")
    void updateCopy() throws Exception {
        when(bookCopyService.updateCopy(any(), any(), any())).thenReturn(duneCopy);

        mockMvc.perform(put("/api/v1/me/copies/42").with(anna())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"condition\": \"FAIR\", \"lendable\": false}"))
                .andExpect(status().isOk());

        verify(bookCopyService).updateCopy(7L, 42L, new UpdateCopyRequest(CopyCondition.FAIR, null, null, false));
    }

    @Test
    @DisplayName("DELETE -> 204; deleting a copy that is not yours -> 404")
    void deleteCopy() throws Exception {
        mockMvc.perform(delete("/api/v1/me/copies/42").with(anna()))
                .andExpect(status().isNoContent());
        verify(bookCopyService).deleteCopy(7L, 42L);

        doThrow(new ResourceNotFoundException("Book copy 99 not found")).when(bookCopyService).deleteCopy(7L, 99L);
        mockMvc.perform(delete("/api/v1/me/copies/99").with(anna()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("without credentials -> 401")
    void requiresLogin() throws Exception {
        mockMvc.perform(get("/api/v1/me/copies"))
                .andExpect(status().isUnauthorized());
    }
}
