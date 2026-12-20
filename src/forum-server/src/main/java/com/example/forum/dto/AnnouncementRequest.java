package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record AnnouncementRequest(
        @NotBlank(message = "公告标题不能为空") String title,
        @NotBlank(message = "公告正文不能为空") String content,
        Boolean pinned) {
}
