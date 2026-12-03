package com.pls.controller;

import com.pls.dto.request.UpdateProfileRequest;
import com.pls.dto.response.UserProfileResponse;
import com.pls.security.SecurityUser;
import com.pls.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserProfileResponse getProfile(@AuthenticationPrincipal SecurityUser currentUser) {
        return userService.getProfile(currentUser.getUserId());
    }

    @PatchMapping
    public UserProfileResponse updateProfile(@AuthenticationPrincipal SecurityUser currentUser,
                                             @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(currentUser.getUserId(), request);
    }
}
