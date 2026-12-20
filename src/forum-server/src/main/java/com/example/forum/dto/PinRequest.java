package com.example.forum.dto;

import jakarta.validation.constraints.NotNull;

public record PinRequest(@NotNull(message = "缺少置顶状态") Boolean pinned) {
}
