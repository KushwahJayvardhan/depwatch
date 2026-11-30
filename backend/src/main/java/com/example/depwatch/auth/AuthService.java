package com.example.depwatch.auth;

import com.example.depwatch.project.User;
import com.example.depwatch.project.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    // Generic message for both "unknown email" and "wrong password" to prevent user enumeration
    private static final String BAD_CREDENTIALS = "Invalid credentials";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public TokenResponse register(RegisterRequest req) {
        if (users.existsByEmail(req.email())) {
            // Return the same 400 regardless of reason to avoid leaking which emails are registered
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration failed");
        }
        User user = users.save(new User(req.email(), encoder.encode(req.password())));
        return new TokenResponse(jwt.issue(user.getId()));
    }

    public TokenResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }
        return new TokenResponse(jwt.issue(user.getId()));
    }
}
