package com.pls.dto.request;

import jakarta.validation.constraints.Size;


public record UpdateProfileRequest(

        @Size(max = 50)
        String displayName,

        @Size(max = 500)
        String bio
) {
}
