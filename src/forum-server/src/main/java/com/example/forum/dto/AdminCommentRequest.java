package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminCommentRequest(
        @NotBlank(message = "评论内容不能为空") String content,
        Long replyToId) {
}
