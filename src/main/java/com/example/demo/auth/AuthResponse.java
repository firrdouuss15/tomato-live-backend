package com.example.demo.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        Long userId,
        String email,
        String role
) {
}