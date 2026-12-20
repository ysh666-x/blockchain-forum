package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SendMessageRequest(
        @NotNull(message = "缺少发送人") Long senderId,
        @NotBlank(message = "私信内容不能为空") String content) {
}
