package com.example.forum.dto;

import java.time.LocalDateTime;

public record FeedbackView(
        long id,
        long userId,
        String userName,
        String content,
        String contact,
        String status,
        String adminReply,
        LocalDateTime repliedAt,
        LocalDateTime createdAt) {
}
