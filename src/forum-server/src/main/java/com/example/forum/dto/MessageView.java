package com.example.forum.dto;

import java.time.LocalDateTime;

public record MessageView(
        Long id,
        Long senderId,
        boolean mine,
        String content,
        LocalDateTime createdAt) {
}
