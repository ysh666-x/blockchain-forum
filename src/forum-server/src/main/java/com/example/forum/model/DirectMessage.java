package com.example.forum.model;

import java.time.LocalDateTime;

public record DirectMessage(
        Long id,
        Long senderId,
        Long receiverId,
        String content,
        LocalDateTime createdAt,
        LocalDateTime readAt) {
}
