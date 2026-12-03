package com.pls.validation;

/**
 * ISBN helpers (BR-COPY-05). ISBNs are stored normalised: digits only, an ISBN-10 may end in 'X'.
 */
public final class IsbnChecksum {

    private IsbnChecksum() {
    }

    /** Removes hyphens and spaces and makes a final 'x' upper case: "978-0-13-235088-4" -> "9780132350884". */
    public static String normalize(String isbn) {
        return isbn.replace("-", "").replace(" ", "").toUpperCase();
    }

    /** Expects a normalised ISBN. */
    public static boolean isValid(String isbn) {
        if (isbn.matches("\\d{9}[\\dX]")) {
            return isValidIsbn10(isbn);
        }
        if (isbn.matches("\\d{13}")) {
            return isValidIsbn13(isbn);
        }
        return false;
    }

    // Weights 10, 9, ..., 1; 'X' stands for 10; the weighted sum must be divisible by 11.
    private static boolean isValidIsbn10(String isbn) {
        int sum = 0;
        for (int i = 0; i < 10; i++) {
            char c = isbn.charAt(i);
            int digit = (c == 'X') ? 10 : c - '0';
            sum += (10 - i) * digit;
        }
        return sum % 11 == 0;
    }

    // Weights alternate 1, 3, 1, 3, ...; the weighted sum must be divisible by 10.
    private static boolean isValidIsbn13(String isbn) {
        int sum = 0;
        for (int i = 0; i < 13; i++) {
            int digit = isbn.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        return sum % 10 == 0;
    }
}
