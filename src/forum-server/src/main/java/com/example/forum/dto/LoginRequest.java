package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "缺少钱包地址") String walletAddress,
        @NotBlank(message = "缺少签名") String signature) {
}
