package com.example.forum.dto;

import java.time.LocalDateTime;

public record NotificationView(
        Long id,
        Long actorId,
        String actorName,
        Long postId,
        String postTitle,
        Long commentId,
        String kind,
        String commentContent,
        boolean read,
        LocalDateTime createdAt) {
}
