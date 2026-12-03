package com.pls.security;

import com.pls.domain.entity.User;
import com.pls.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Called by Spring Security on every authenticated request to load the user behind the credentials.
 * The login may be a username or an email (FR-AUTH-04). Usernames cannot contain '@' (BR-ACC-01),
 * so an '@' means the user typed an email.
 */
@Service
public class PlsUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public PlsUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        User user = (login.contains("@")
                ? userRepository.findByEmailIgnoreCase(login)
                : userRepository.findByUsernameIgnoreCase(login))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return new SecurityUser(user);
    }
}
