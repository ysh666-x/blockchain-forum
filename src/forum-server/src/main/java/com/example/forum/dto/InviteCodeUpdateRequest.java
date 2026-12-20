package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record InviteCodeUpdateRequest(@NotBlank(message = "邀请码不能为空") String inviteCode) {
}
