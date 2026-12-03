package com.pls.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sends real HTTP requests (without starting a server or a database) to a small test controller
 * that throws each kind of exception, and checks the JSON produced by {@link GlobalExceptionHandler}.
 * Security filters are switched off: this test is about error responses, not about login.
 */
@WebMvcTest(controllers = GlobalExceptionHandlerTest.ThrowingController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandlerTest.ThrowingController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("ResourceNotFoundException -> 404 with the full error body")
    void notFound() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").isString())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Book copy 42 not found"))
                .andExpect(jsonPath("$.path").value("/test/not-found"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    @DisplayName("BusinessRuleException -> 409")
    void businessRule() throws Exception {
        mockMvc.perform(get("/test/business-rule"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("A copy that is on loan cannot be deleted"));
    }

    @Test
    @DisplayName("DuplicateResourceException -> 409 (subclass of BusinessRuleException)")
    void duplicate() throws Exception {
        mockMvc.perform(get("/test/duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username is already taken"));
    }

    @Test
    @DisplayName("invalid request body -> 400 with one field error per invalid field")
    void invalidBody() throws Exception {
        mockMvc.perform(post("/test/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"authors\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)))
                .andExpect(jsonPath("$.fieldErrors[*].field", containsInAnyOrder("title", "authors")))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"));
    }

    @Test
    @DisplayName("broken JSON -> 400")
    void brokenJson() throws Exception {
        mockMvc.perform(post("/test/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    @Test
    @DisplayName("JSON value of the wrong type -> 400 naming the field")
    void wrongValueType() throws Exception {
        mockMvc.perform(post("/test/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dune\", \"authors\": \"Herbert\", \"year\": \"long ago\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("year"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("has an invalid value"));
    }

    @Test
    @DisplayName("text where a number is expected -> 400")
    void typeMismatch() throws Exception {
        mockMvc.perform(get("/test/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'id' has an invalid value"));
    }

    @Test
    @DisplayName("missing required parameter -> 400")
    void missingParameter() throws Exception {
        mockMvc.perform(get("/test/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parameter 'q' is required"));
    }

    @Test
    @DisplayName("parameter breaks a constraint (page size above 100) -> 400 with field error")
    void invalidParameter() throws Exception {
        mockMvc.perform(get("/test/page").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be less than or equal to 100"));
    }

    @Test
    @DisplayName("unknown address -> 404")
    void unknownAddress() throws Exception {
        mockMvc.perform(get("/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No endpoint or page at this address"));
    }

    @Test
    @DisplayName("wrong HTTP method -> 405")
    void wrongMethod() throws Exception {
        mockMvc.perform(delete("/test/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Method DELETE is not supported here"));
    }

    @Test
    @DisplayName("database constraint violation -> 409 without database details")
    void dataIntegrity() throws Exception {
        mockMvc.perform(get("/test/db-constraint"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The request conflicts with existing data"))
                .andExpect(jsonPath("$.message", not(containsString("ux_users"))));
    }

    @Test
    @DisplayName("unexpected exception -> 500 without internal details")
    void unexpected() throws Exception {
        mockMvc.perform(get("/test/bug"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
                .andExpect(content().string(not(containsString("NullPointerException"))));
    }

    record BookRequest(@NotBlank String title, @NotBlank String authors, Integer year) {
    }

    @RestController
    @RequestMapping("/test")
    static class ThrowingController {

        @GetMapping("/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Book copy 42 not found");
        }

        @GetMapping("/business-rule")
        void businessRule() {
            throw new BusinessRuleException("A copy that is on loan cannot be deleted");
        }

        @GetMapping("/duplicate")
        void duplicate() {
            throw new DuplicateResourceException("Username is already taken");
        }

        @PostMapping("/books")
        void create(@Valid @RequestBody BookRequest request) {
        }

        @GetMapping("/items/{id}")
        void item(@PathVariable Long id) {
        }

        @GetMapping("/search")
        void search(@RequestParam String q) {
        }

        @GetMapping("/page")
        void page(@RequestParam @Max(100) int size) {
        }

        @GetMapping("/db-constraint")
        void dbConstraint() {
            throw new DataIntegrityViolationException("duplicate key value violates unique constraint \"ux_users_username_lower\"");
        }

        @GetMapping("/bug")
        void bug() {
            throw new NullPointerException("simulated bug");
        }
    }
}
