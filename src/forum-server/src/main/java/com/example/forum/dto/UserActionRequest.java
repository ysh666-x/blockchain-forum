package com.example.forum.dto;

import jakarta.validation.constraints.NotNull;

public record UserActionRequest(@NotNull(message = "缺少用户") Long userId) {
}
