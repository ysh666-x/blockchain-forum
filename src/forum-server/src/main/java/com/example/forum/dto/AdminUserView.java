package com.example.forum.dto;

import java.time.LocalDateTime;

public record AdminUserView(
        long id,
        String customerNo,
        String name,
        String role,
        int status,
        String walletAddress,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt,
        String inviteCode,
        int registered) {
}
