package com.pls.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotNull
        @Pattern(regexp = "^[A-Za-z0-9_.]{3,30}$",
                message = "must be 3-30 characters long and contain only letters, digits, '_' or '.'")
        String username,

        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotNull
        @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "must contain at least one letter and one digit")
        String password
) {
}
