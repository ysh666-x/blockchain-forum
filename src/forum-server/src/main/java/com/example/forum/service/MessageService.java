package com.example.forum.service;

import com.example.forum.common.BizException;
import com.example.forum.common.TextLimits;
import com.example.forum.dto.ChatView;
import com.example.forum.dto.ConversationView;
import com.example.forum.dto.MessageView;
import com.example.forum.dto.UnreadView;
import com.example.forum.model.CustomerAccount;
import com.example.forum.model.DirectMessage;
import com.example.forum.repository.MessageRepository;
import com.example.forum.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MessageService {

    public static final int MAX_MESSAGE_BYTES = 500;

    private final MessageRepository messageRepository;
    private final NotificationRepository notificationRepository;
    private final UserService userService;

    public MessageService(MessageRepository messageRepository,
                          NotificationRepository notificationRepository,
                          UserService userService) {
        this.messageRepository = messageRepository;
        this.notificationRepository = notificationRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<ConversationView> conversations(long userId) {
        userService.require(userId);
        List<DirectMessage> latest = messageRepository.findLatestPerPeer(userId);
        if (latest.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> unread = messageRepository.countUnreadMap(userId);
        List<Long> peerIds = latest.stream()
                .map(m -> m.senderId().equals(userId) ? m.receiverId() : m.senderId())
                .toList();
        Map<Long, CustomerAccount> peers = userService.mapByIds(peerIds);

        List<ConversationView> result = new ArrayList<>();
        for (DirectMessage message : latest) {
            long peerId = message.senderId().equals(userId) ? message.receiverId() : message.senderId();
            CustomerAccount peer = peers.get(peerId);
            if (peer == null) {
                continue;
            }
            result.add(new ConversationView(
                    peerId,
                    peer.customerName(),
                    peer.role(),
                    message.content(),
                    message.createdAt(),
                    unread.getOrDefault(peerId, 0L)
            ));
        }
        return result;
    }

    /** 打开某个私信对话，并把对方发给我的未读私信标为已读。 */
    @Transactional
    public ChatView openConversation(long userId, long peerId) {
        CustomerAccount me = userService.requireActive(userId);
        CustomerAccount peer = userService.require(peerId);
        if (me.id().equals(peer.id())) {
            throw BizException.badRequest("不能给自己发私信");
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        messageRepository.markConversationRead(me.id(), peer.id(), now);

        List<MessageView> messages = messageRepository.findConversation(me.id(), peer.id()).stream()
                .map(m -> new MessageView(
                        m.id(),
                        m.senderId(),
                        m.senderId().equals(me.id()),
                        m.content(),
                        m.createdAt()))
                .toList();
        return new ChatView(peer.id(), peer.customerName(), peer.role(), messages);
    }

    @Transactional
    public MessageView send(long senderId, long peerId, String rawContent) {
        CustomerAccount me = userService.requireActive(senderId);
        CustomerAccount peer = userService.requireActive(peerId);
        if (me.id().equals(peer.id())) {
            throw BizException.badRequest("不能给自己发私信");
        }
        String content = rawContent == null ? "" : rawContent.strip();
        if (content.isEmpty()) {
            throw BizException.badRequest("私信内容不能为空");
        }
        if (TextLimits.utf8Length(content) > MAX_MESSAGE_BYTES) {
            throw BizException.badRequest("私信不能超过 500 字节（约 166 个汉字）");
        }

        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        long id = messageRepository.insert(me.id(), peer.id(), content, now);
        return new MessageView(id, me.id(), true, content, now);
    }

    @Transactional(readOnly = true)
    public UnreadView unread(long userId) {
        userService.require(userId);
        long messages = messageRepository.countUnreadBySender(userId);
        long replies = notificationRepository.countUnread(userId);
        return new UnreadView(messages, replies, messages + replies);
    }
}
