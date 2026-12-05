package com.pls.repository;

import com.pls.domain.entity.User;
import com.pls.domain.enums.LibraryVisibility;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    // Part of the username, ignoring upper/lower case: "an" finds "anna" and "Ivan".
    Page<User> findByUsernameContainingIgnoreCaseAndLibraryVisibility(String part, LibraryVisibility visibility,
                                                                      Pageable pageable);
}
