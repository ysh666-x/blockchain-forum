package com.example.forum.dto;

public record NonceResponse(String nonce, String message, long expiresInSeconds) {
}
