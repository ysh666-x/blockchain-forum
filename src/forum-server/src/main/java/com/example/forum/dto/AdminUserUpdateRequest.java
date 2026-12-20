package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AdminUserUpdateRequest(
        @NotBlank(message = "姓名不能为空") String name,
        @NotBlank(message = "客户编号不能为空") String customerNo,
        @NotBlank(message = "角色不能为空") String role,
        @NotNull(message = "缺少状态") Integer status,
        String walletAddress,
        @NotBlank(message = "邀请码不能为空") String inviteCode,
        @NotNull(message = "缺少白名单注册标记") Integer registered) {
}
