package com.example.forum.dto;

public record AdminCommentResponse(long postId, long commentId, long replyToId, String txHash) {
}
