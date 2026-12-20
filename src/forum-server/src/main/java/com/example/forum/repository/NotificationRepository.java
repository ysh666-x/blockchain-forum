package com.example.forum.repository;

import com.example.forum.dto.NotificationView;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class NotificationRepository {

    /** 有人评论了我的帖子 */
    public static final String KIND_POST_COMMENT = "POST_COMMENT";
    /** 有人回复了我的评论 */
    public static final String KIND_COMMENT_REPLY = "COMMENT_REPLY";

    private static final RowMapper<NotificationView> VIEW_MAPPER = (rs, rowNum) -> new NotificationView(
            rs.getLong("id"),
            rs.getLong("actor_id"),
            rs.getString("actor_name"),
            rs.getLong("post_id"),
            rs.getString("post_title"),
            rs.getLong("comment_id"),
            rs.getString("kind"),
            rs.getString("comment_content"),
            rs.getObject("read_at") != null,
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcClient jdbcClient;

    public NotificationRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /** 链上评论事件同步后写入回复通知；(user_id, comment_id) 唯一，重复轮询不会重复插入 */
    public void insertIgnore(long userId, long actorId, long postId, long commentId, String kind,
                             String postTitle, String commentContent, LocalDateTime createdAt) {
        jdbcClient.sql("""
                        INSERT IGNORE INTO reply_notification
                            (user_id, actor_id, post_id, comment_id, kind, post_title, comment_content, created_at)
                        VALUES (:userId, :actorId, :postId, :commentId, :kind, :postTitle, :commentContent, :createdAt)
                        """)
                .param("userId", userId)
                .param("actorId", actorId)
                .param("postId", postId)
                .param("commentId", commentId)
                .param("kind", kind)
                .param("postTitle", postTitle == null ? "" : postTitle)
                .param("commentContent", commentContent == null ? "" : commentContent)
                .param("createdAt", Timestamp.valueOf(createdAt))
                .update();
    }

    public List<NotificationView> findByUser(long userId) {
        return jdbcClient.sql("""
                        SELECT n.id, n.actor_id, a.customer_name AS actor_name,
                               n.post_id, n.post_title, n.comment_id, n.kind, n.comment_content,
                               n.read_at, n.created_at
                        FROM reply_notification n
                        JOIN customer_account a ON a.id = n.actor_id
                        WHERE n.user_id = :userId
                        ORDER BY n.created_at DESC, n.id DESC
                        LIMIT 100
                        """)
                .param("userId", userId)
                .query(VIEW_MAPPER)
                .list();
    }

    public int markRead(long id, long userId, LocalDateTime readAt) {
        return jdbcClient.sql("UPDATE reply_notification SET read_at = :readAt "
                        + "WHERE id = :id AND user_id = :userId")
                .param("readAt", Timestamp.valueOf(readAt))
                .param("id", id)
                .param("userId", userId)
                .update();
    }

    public int markAllRead(long userId, LocalDateTime readAt) {
        return jdbcClient.sql("UPDATE reply_notification SET read_at = :readAt "
                        + "WHERE user_id = :userId AND read_at IS NULL")
                .param("readAt", Timestamp.valueOf(readAt))
                .param("userId", userId)
                .update();
    }

    public long countUnread(long userId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM reply_notification "
                        + "WHERE user_id = :userId AND read_at IS NULL")
                .param("userId", userId)
                .query(Long.class)
                .single();
    }
}
