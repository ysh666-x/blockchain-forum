package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReportCreateRequest(
        @NotBlank(message = "缺少举报类型") String targetType,
        @NotNull(message = "缺少帖子编号") Long postId,
        Long commentId,
        @NotBlank(message = "请选择或填写举报原因") String reason,
        String detail) {
}
