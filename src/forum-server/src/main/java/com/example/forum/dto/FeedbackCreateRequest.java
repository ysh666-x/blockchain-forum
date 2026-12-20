package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record FeedbackCreateRequest(
        @NotBlank(message = "反馈内容不能为空") String content,
        String contact) {
}
