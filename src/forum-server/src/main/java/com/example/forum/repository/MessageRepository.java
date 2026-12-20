package com.example.forum.repository;

import com.example.forum.model.DirectMessage;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class MessageRepository {

    private static final String COLUMNS =
            "id, sender_id, receiver_id, content, created_at, read_at";

    private static final RowMapper<DirectMessage> ROW_MAPPER = (rs, rowNum) -> new DirectMessage(
            rs.getLong("id"),
            rs.getLong("sender_id"),
            rs.getLong("receiver_id"),
            rs.getString("content"),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("read_at", LocalDateTime.class)
    );

    private final JdbcClient jdbcClient;

    public MessageRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public long insert(long senderId, long receiverId, String content, LocalDateTime createdAt) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcClient.sql("""
                        INSERT INTO direct_message (sender_id, receiver_id, content, created_at)
                        VALUES (:senderId, :receiverId, :content, :createdAt)
                        """)
                .param("senderId", senderId)
                .param("receiverId", receiverId)
                .param("content", content)
                .param("createdAt", Timestamp.valueOf(createdAt))
                .update(keyHolder, "id");
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("插入私信后未取得主键");
        }
        return key.longValue();
    }

    public List<DirectMessage> findConversation(long userId, long peerId) {
        return jdbcClient.sql("SELECT " + COLUMNS + " FROM v_message_detail "
                        + "WHERE (sender_id = :userId AND receiver_id = :peerId) "
                        + "OR (sender_id = :peerId AND receiver_id = :userId) "
                        + "ORDER BY created_at ASC, id ASC")
                .param("userId", userId)
                .param("peerId", peerId)
                .query(ROW_MAPPER)
                .list();
    }

    /** 每个对话对象只取最新一条消息，用于消息页会话列表。 */
    public List<DirectMessage> findLatestPerPeer(long userId) {
        return jdbcClient.sql("""
                        SELECT m.id, m.sender_id, m.receiver_id, m.content, m.created_at, m.read_at
                        FROM v_message_detail m
                        JOIN (
                            SELECT CASE WHEN sender_id = :me THEN receiver_id ELSE sender_id END AS peer_id,
                                   MAX(id) AS max_id
                            FROM v_message_detail
                            WHERE sender_id = :me2 OR receiver_id = :me2
                            GROUP BY peer_id
                        ) t ON m.id = t.max_id
                        ORDER BY m.created_at DESC, m.id DESC
                        """)
                .param("me", userId)
                .param("me2", userId)
                .query(ROW_MAPPER)
                .list();
    }

    public int markConversationRead(long receiverId, long senderId, LocalDateTime readAt) {
        return jdbcClient.sql("UPDATE direct_message SET read_at = :readAt "
                        + "WHERE receiver_id = :receiverId AND sender_id = :senderId AND read_at IS NULL")
                .param("readAt", Timestamp.valueOf(readAt))
                .param("receiverId", receiverId)
                .param("senderId", senderId)
                .update();
    }

    public long countUnreadBySender(long receiverId) {
        return countUnreadMap(receiverId).values().stream().mapToLong(Long::longValue).sum();
    }

    public Map<Long, Long> countUnreadMap(long receiverId) {
        Map<Long, Long> result = new HashMap<>();
        jdbcClient.sql("SELECT sender_id, COUNT(*) AS cnt FROM v_message_detail "
                        + "WHERE receiver_id = :receiverId AND read_at IS NULL GROUP BY sender_id")
                .param("receiverId", receiverId)
                .query((rs, rowNum) -> Map.entry(rs.getLong("sender_id"), rs.getLong("cnt")))
                .list()
                .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
        return result;
    }
}
