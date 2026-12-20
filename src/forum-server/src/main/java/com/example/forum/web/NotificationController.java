package com.example.forum.web;

import com.example.forum.common.ApiResponse;
import com.example.forum.dto.NotificationView;
import com.example.forum.dto.UserActionRequest;
import com.example.forum.service.NotificationService;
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
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<List<NotificationView>> list(@RequestParam long userId) {
        return ApiResponse.ok(notificationService.list(userId));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable long id, @Valid @RequestBody UserActionRequest request) {
        notificationService.markRead(id, request.userId());
        return ApiResponse.ok(null);
    }

    @PostMapping("/read-all")
    public ApiResponse<Void> markAllRead(@Valid @RequestBody UserActionRequest request) {
        notificationService.markAllRead(request.userId());
        return ApiResponse.ok(null);
    }
}
