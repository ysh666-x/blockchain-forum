package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AdminPollCreateRequest(
        @NotBlank(message = "投票标题不能为空") String title,
        @NotBlank(message = "投票说明不能为空") String content,
        @NotNull(message = "缺少投票选项") List<String> options,
        @NotNull(message = "缺少结束时间") Long endTime) {
}
