package com.pls.dto.response;

import java.time.Instant;

public record UserProfileResponse(
        String username,
        String email,
        String displayName,
        String bio,
        Instant memberSince
) implements ProfileView {
}
