package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.ChatView;
import com.example.forum.dto.ConversationView;
import com.example.forum.dto.MessageView;
import com.example.forum.dto.SendMessageRequest;
import com.example.forum.dto.UnreadView;
import com.example.forum.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationView>> conversations(@RequestParam long userId) {
        return ApiResponse.ok(messageService.conversations(userId));
    }

    @GetMapping("/unread")
    public ApiResponse<UnreadView> unread(@RequestParam long userId) {
        return ApiResponse.ok(messageService.unread(userId));
    }

    @GetMapping("/{peerId}")
    public ApiResponse<ChatView> conversation(@PathVariable long peerId, @RequestParam long userId) {
        return ApiResponse.ok(messageService.openConversation(userId, peerId));
    }

    @PostMapping("/{peerId}")
    public ApiResponse<MessageView> send(@PathVariable long peerId,
                                         @Valid @RequestBody SendMessageRequest request) {
        return ApiResponse.ok(messageService.send(request.senderId(), peerId, request.content()));
    }
}
