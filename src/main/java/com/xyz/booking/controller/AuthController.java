package com.xyz.booking.controller;

import com.xyz.booking.dto.auth.LoginRequest;
import com.xyz.booking.dto.auth.LoginResponse;
import com.xyz.booking.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Map<String, Long> DEMO_USERS = Map.of(
            "customer1", 101L,
            "partner1", 201L,
            "admin1", 301L
    );

    private final JwtService jwtService;

    public AuthController(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {

        String normalizedRole = normalizeRole(request.getRole());
        Long userId = DEMO_USERS.getOrDefault(request.getUsername(), 999L);

        String token = jwtService.generateToken(
                userId,
                request.getUsername(),
                normalizedRole
        );

        return ResponseEntity.ok(
                LoginResponse.builder()
                        .token(token)
                        .tokenType("Bearer")
                        .userId(userId)
                        .username(request.getUsername())
                        .role(normalizedRole)
                        .build()
        );
    }

    private String normalizeRole(String rawRole) {
        String role = rawRole.trim().toUpperCase();
        if (!role.startsWith("ROLE_")) {
            role = "ROLE_" + role;
        }

        if (!role.equals("ROLE_CUSTOMER")
                && !role.equals("ROLE_PARTNER")
                && !role.equals("ROLE_ADMIN")) {
            throw new IllegalArgumentException("Supported roles are CUSTOMER, PARTNER, ADMIN");
        }

        return role;
    }
}