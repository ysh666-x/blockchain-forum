package com.example.forum.dto;

public record AnnouncementResponse(long postId, String txHash, boolean pinned) {
}
