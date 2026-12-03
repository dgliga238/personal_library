package com.pls.service;

import com.pls.domain.entity.User;
import com.pls.dto.request.RegisterRequest;
import com.pls.dto.request.UpdateProfileRequest;
import com.pls.dto.response.UserProfileResponse;
import com.pls.exception.DuplicateResourceException;
import com.pls.exception.ResourceNotFoundException;
import com.pls.mapper.view.OwnerViewFactory;
import com.pls.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OwnerViewFactory ownerViewFactory;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       OwnerViewFactory ownerViewFactory) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.ownerViewFactory = ownerViewFactory;
    }

    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        String email = request.email().trim();
        // FR-AUTH-02: both checks ignore case. The unique indexes in the DB are the final safety net.
        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new DuplicateResourceException("Username is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        User user = new User(request.username(), email, passwordEncoder.encode(request.password()));
        return ownerViewFactory.createProfileView(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        return ownerViewFactory.createProfileView(findUser(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUser(userId);
        if (request.displayName() != null) {
            user.setDisplayName(blankToNull(request.displayName()));
        }
        if (request.bio() != null) {
            user.setBio(blankToNull(request.bio()));
        }
        // No save() needed: the entity is managed, so Hibernate writes the changes when the transaction commits.
        return ownerViewFactory.createProfileView(user);
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private static String blankToNull(String value) {
        return value.isBlank() ? null : value.trim();
    }
}
