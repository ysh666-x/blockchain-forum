package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.dto.NotificationView;
import com.example.forum.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserService userService;

    public NotificationService(NotificationRepository notificationRepository, UserService userService) {
        this.notificationRepository = notificationRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<NotificationView> list(long userId) {
        userService.require(userId);
        return notificationRepository.findByUser(userId);
    }

    @Transactional
    public void markRead(long id, long userId) {
        userService.require(userId);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        int updated = notificationRepository.markRead(id, userId, now);
        if (updated == 0) {
            throw BizException.notFound("通知不存在");
        }
    }

    @Transactional
    public void markAllRead(long userId) {
        userService.require(userId);
        notificationRepository.markAllRead(userId, LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS));
    }
}
