package com.studyplanner.user;

import com.studyplanner.error.BadRequestException;
import com.studyplanner.error.ConflictException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Registers users and loads them for Spring Security during login. */
@Service
public class UserService implements UserDetailsService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest request) {
        String username = normalize(request.username());

        // BCrypt accepts at most 72 bytes, and some letters use more than one byte.
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password is too long");
        }
        if (users.existsByUsername(username)) {
            throw new ConflictException("Username is already taken");
        }
        try {
            users.save(new User(username, passwordEncoder.encode(request.password())));
        } catch (DataIntegrityViolationException e) {
            // Two people registered the same name at the same moment.
            throw new ConflictException("Username is already taken");
        }
        return new UserResponse(username);
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        User user = users.findByUsername(normalize(username))
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles("USER")
                .build();
    }

    private String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
