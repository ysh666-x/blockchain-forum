package com.example.forum.model;

import java.time.LocalDateTime;

/** 演示账号视图，只映射页面需要用到的字段，不携带任何口令信息。 */
public record CustomerAccount(
        Long id,
        String customerNo,
        String customerName,
        String loginName,
        String role,
        String walletAddress,
        Integer status,
        LocalDateTime createdAt) {
}
