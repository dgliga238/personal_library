package com.pls.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IsbnChecksumTest {

    @Test
    @DisplayName("normalize removes hyphens and spaces and upper-cases a final x")
    void normalize() {
        assertEquals("9780132350884", IsbnChecksum.normalize("978-0-13-235088-4"));
        assertEquals("080442957X", IsbnChecksum.normalize("0 8044 2957 x"));
    }

    @ParameterizedTest(name = "{0} is valid")
    @ValueSource(strings = {"9780132350884", "0132350882", "9780441013593", "0441013597", "080442957X"})
    @DisplayName("accepts valid ISBN-10 and ISBN-13 (also with X as check digit)")
    void acceptsValid(String isbn) {
        assertTrue(IsbnChecksum.isValid(isbn));
    }

    @ParameterizedTest(name = "{0} is invalid")
    @ValueSource(strings = {"9780132350885", "0132350881", "978013235088", "97801323508844", "97801323508X4", "abcdefghij", ""})
    @DisplayName("rejects wrong check digits, wrong lengths and letters")
    void rejectsInvalid(String isbn) {
        assertFalse(IsbnChecksum.isValid(isbn));
    }
}
