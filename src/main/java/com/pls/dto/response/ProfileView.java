package com.pls.dto.response;

import java.time.Instant;

/**
 * Abstract product of the Abstract Factory pattern: how one user's profile is shown.
 */
public interface ProfileView {

    String username();

    String displayName();

    String bio();

    Instant memberSince();
}
