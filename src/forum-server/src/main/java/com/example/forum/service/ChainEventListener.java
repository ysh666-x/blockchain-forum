package com.example.forum.service;

import com.example.forum.model.CustomerAccount;
import com.example.forum.repository.NotificationRepository;
import com.example.forum.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/// 轮询链上 CommentAdded 事件，写入链下回复通知：
/// 1) 通知帖子作者（有人评论了你的帖子）；
/// 2) 若评论是回复某条评论，再通知被回复评论的作者（有人回复了你的评论）。
@Component
public class ChainEventListener {

    private static final Logger log = LoggerFactory.getLogger(ChainEventListener.class);

    private final ChainService chainService;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public ChainEventListener(ChainService chainService,
                              UserRepository userRepository,
                              NotificationRepository notificationRepository) {
        this.chainService = chainService;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    @Scheduled(fixedDelay = 2000L, initialDelay = 1500L)
    public void syncCommentNotifications() {
        List<ChainService.ChainCommentEvent> events = chainService.listCommentEvents();
        if (events.isEmpty()) {
            return;
        }
        for (ChainService.ChainCommentEvent event : events) {
            try {
                handleCommentEvent(event);
            } catch (Exception e) {
                log.debug("skip chain comment event {}: {}", event.commentId(), e.getMessage());
            }
        }
    }

    private void handleCommentEvent(ChainService.ChainCommentEvent event) {
        Optional<CustomerAccount> commenter = userRepository.findByWalletAddress(event.authorAddress());
        if (commenter.isEmpty()) {
            return;
        }
        String postTitle = null;
        Long notifiedPostAuthorId = null;

        String postAuthorAddress = chainService.getPostAuthor(event.postId());
        if (postAuthorAddress != null && !postAuthorAddress.isBlank()
                && !postAuthorAddress.equalsIgnoreCase(event.authorAddress())) {
            Optional<CustomerAccount> postAuthor = userRepository.findByWalletAddress(postAuthorAddress);
            if (postAuthor.isPresent()) {
                postTitle = chainService.getPostTitle(event.postId());
                notificationRepository.insertIgnore(
                        postAuthor.get().id(),
                        commenter.get().id(),
                        event.postId(),
                        event.commentId(),
                        NotificationRepository.KIND_POST_COMMENT,
                        postTitle,
                        event.content(),
                        event.createdAt());
                notifiedPostAuthorId = postAuthor.get().id();
            }
        }

        ChainService.CommentReplyInfo commentInfo = chainService.getCommentReplyInfo(event.commentId());
        if (commentInfo.replyToId() <= 0) {
            return;
        }
        // 被回复评论的作者
        ChainService.CommentReplyInfo parentInfo = chainService.getCommentReplyInfo(commentInfo.replyToId());
        String parentAuthorAddress = parentInfo.authorAddress();
        if (parentAuthorAddress == null || parentAuthorAddress.isBlank()
                || parentAuthorAddress.equalsIgnoreCase(event.authorAddress())) {
            return;
        }
        Optional<CustomerAccount> parentAuthor = userRepository.findByWalletAddress(parentAuthorAddress);
        if (parentAuthor.isEmpty()) {
            return;
        }
        // 被回复的人就是帖子作者时，上面已经发过“评论了你的帖子”，不再重复通知
        if (notifiedPostAuthorId != null && notifiedPostAuthorId.equals(parentAuthor.get().id())) {
            return;
        }
        if (postTitle == null) {
            postTitle = chainService.getPostTitle(event.postId());
        }
        notificationRepository.insertIgnore(
                parentAuthor.get().id(),
                commenter.get().id(),
                event.postId(),
                event.commentId(),
                NotificationRepository.KIND_COMMENT_REPLY,
                postTitle,
                event.content(),
                event.createdAt());
    }
}