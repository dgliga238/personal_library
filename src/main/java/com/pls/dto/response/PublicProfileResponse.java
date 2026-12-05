package com.pls.dto.response;

import java.time.Instant;

// A profile as other users see it: no email.
public record PublicProfileResponse(
        String username,
        String displayName,
        String bio,
        Instant memberSince,
        long copyCount
) implements ProfileView {
}
