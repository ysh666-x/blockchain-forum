package com.example.forum.dto;

import jakarta.validation.constraints.NotBlank;

public record NonceRequest(@NotBlank(message = "缺少钱包地址") String walletAddress) {
}
