package com.pls.mapper;

import com.pls.domain.entity.User;
import com.pls.dto.response.UserProfileResponse;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserProfileResponse toProfileResponse(User user) {
        return new UserProfileResponse(
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getBio(),
                user.getCreatedAt());
    }
}
