package com.example.forum.dto;

import java.time.LocalDateTime;

public record ConversationView(
        Long peerId,
        String name,
        String role,
        String lastContent,
        LocalDateTime lastAt,
        long unreadCount) {
}
