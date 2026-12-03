package com.pls.controller;

import com.pls.dto.request.RegisterRequest;
import com.pls.dto.response.UserProfileResponse;
import com.pls.security.SecurityUser;
import com.pls.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    // The credentials are checked by Spring Security before this method runs; reaching it means they are correct.
    @PostMapping("/login")
    public UserProfileResponse login(@AuthenticationPrincipal SecurityUser currentUser) {
        return userService.getProfile(currentUser.getUserId());
    }
}
