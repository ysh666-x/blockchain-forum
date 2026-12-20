package com.example.forum.dto;

public record PinResponse(long postId, boolean pinned, String txHash) {
}
