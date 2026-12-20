package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record WhitelistCreateRequest(
        @NotBlank(message = "姓名不能为空") String name,
        String customerNo,
        String role,
        @NotBlank(message = "邀请码不能为空") String inviteCode) {
}
