package com.pls.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiErrorTest {

    @Test
    @DisplayName("fills status code and reason phrase from the HttpStatus")
    void fillsStatusAndReason() {
        ApiError error = ApiError.builder()
                .status(HttpStatus.NOT_FOUND)
                .message("Book copy 42 not found")
                .path("/api/v1/me/copies/42")
                .build();

        assertEquals(404, error.getStatus());
        assertEquals("Not Found", error.getError());
        assertEquals("Book copy 42 not found", error.getMessage());
        assertEquals("/api/v1/me/copies/42", error.getPath());
        assertNotNull(error.getTimestamp());
        assertTrue(error.getFieldErrors().isEmpty());
    }

    @Test
    @DisplayName("collects field errors in the order they were added")
    void collectsFieldErrors() {
        ApiError error = ApiError.builder()
                .status(HttpStatus.BAD_REQUEST)
                .message("Validation failed")
                .path("/api/v1/me/copies")
                .fieldError("title", "must not be blank")
                .fieldError("authors", "must not be blank")
                .build();

        assertEquals(2, error.getFieldErrors().size());
        assertEquals(new ApiError.FieldErrorDetail("title", "must not be blank"), error.getFieldErrors().get(0));
        assertEquals("authors", error.getFieldErrors().get(1).field());
    }

    @Test
    @DisplayName("field error list cannot be changed after build()")
    void fieldErrorsAreReadOnly() {
        ApiError error = ApiError.builder()
                .status(HttpStatus.BAD_REQUEST).message("Validation failed").path("/x")
                .fieldError("title", "must not be blank")
                .build();

        assertThrows(UnsupportedOperationException.class,
                () -> error.getFieldErrors().add(new ApiError.FieldErrorDetail("hack", "hack")));
    }

    @Test
    @DisplayName("uses the given timestamp when one is set")
    void usesGivenTimestamp() {
        Instant fixed = Instant.parse("2026-12-03T10:15:30Z");

        ApiError error = ApiError.builder()
                .timestamp(fixed).status(HttpStatus.CONFLICT).message("Copy is on loan").path("/x")
                .build();

        assertEquals(fixed, error.getTimestamp());
    }

    @Test
    @DisplayName("rejects a missing status, message or path")
    void rejectsMissingRequiredFields() {
        assertThrows(IllegalStateException.class,
                () -> ApiError.builder().message("m").path("/x").build());
        assertThrows(IllegalStateException.class,
                () -> ApiError.builder().status(HttpStatus.CONFLICT).path("/x").build());
        assertThrows(IllegalStateException.class,
                () -> ApiError.builder().status(HttpStatus.CONFLICT).message("m").build());
    }
}
