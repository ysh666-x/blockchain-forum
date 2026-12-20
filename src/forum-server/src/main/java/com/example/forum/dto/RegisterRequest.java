package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank(message = "请填写姓名") String name,
        @NotBlank(message = "请填写邀请码") String inviteCode) {
}
