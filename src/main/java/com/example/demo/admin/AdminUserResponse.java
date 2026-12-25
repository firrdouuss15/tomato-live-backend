package com.example.demo.admin;

import java.time.LocalDateTime;

public record AdminUserResponse(
        Long id,
        String email,
        String role,
        boolean enabled,
        LocalDateTime createdAt
) {
}