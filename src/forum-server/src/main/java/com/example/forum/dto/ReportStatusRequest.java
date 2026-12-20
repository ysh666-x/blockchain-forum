package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record ReportStatusRequest(@NotBlank(message = "缺少处理状态") String status) {
}
