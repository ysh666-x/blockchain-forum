package com.example.forum.dto;

import java.time.LocalDateTime;

public record ReportView(
        long id,
        String targetType,
        long postId,
        Long commentId,
        long reporterId,
        String reporterName,
        String reason,
        String detail,
        String status,
        LocalDateTime createdAt,
        LocalDateTime handledAt) {
}
