package com.example.forum.dto;

import java.time.LocalDateTime;

public record UserProfile(
        Long id,
        String customerNo,
        String name,
        String role,
        String walletAddress,
        LocalDateTime createdAt,
        long postCount,
        long commentCount) {
}
