package com.example.forum.dto;

import java.util.List;

public record ChatView(
        Long peerId,
        String peerName,
        String peerRole,
        List<MessageView> messages) {
}
