package com.analytics.security;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Demo in-memory auth. Replace with a real UserDetailsService backed by DB in
 * production.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtService jwt;
    private final PasswordEncoder enc;

    /** username -> {hash, roles}. Bootstrapped at startup. */
    private final Map<String, UserRecord> users;

    public AuthController(JwtService jwt, PasswordEncoder enc) {
        this.jwt = jwt;
        this.enc = enc;
        this.users = Map.of(
                "admin", new UserRecord(enc.encode("admin123"), List.of("ADMIN", "ANALYST")),
                "analyst", new UserRecord(enc.encode("pass123"), List.of("ANALYST")));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest req) {
        UserRecord u = users.get(req.getUsername());
        if (u == null || !enc.matches(req.getPassword(), u.hash())) {
            throw new IllegalArgumentException("Invalid credentials");
        }
        String token = jwt.generate(req.getUsername(), u.roles());
        return Map.of("token", token, "username", req.getUsername(), "roles", u.roles());
    }

    @Data
    public static class LoginRequest {
        @NotBlank
        private String username;
        @NotBlank
        private String password;
    }

    private record UserRecord(String hash, List<String> roles) {
    }
}
