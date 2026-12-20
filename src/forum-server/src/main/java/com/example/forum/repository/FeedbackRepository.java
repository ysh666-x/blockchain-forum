package com.example.forum.repository;

import com.example.forum.dto.FeedbackView;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FeedbackRepository {

    private static final String SELECT = """
            SELECT f.id, f.user_id, COALESCE(a.customer_name, '未知用户') AS user_name,
                   f.content, f.contact, f.status, f.admin_reply, f.replied_at, f.created_at
            FROM feedback f
            LEFT JOIN customer_account a ON a.id = f.user_id
            """;

    private static final RowMapper<FeedbackView> ROW_MAPPER = (rs, rowNum) -> new FeedbackView(
            rs.getLong("id"),
            rs.getLong("user_id"),
            rs.getString("user_name"),
            rs.getString("content"),
            rs.getString("contact"),
            rs.getString("status"),
            rs.getString("admin_reply"),
            rs.getObject("replied_at", LocalDateTime.class),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcClient jdbcClient;

    public FeedbackRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public long insert(long userId, String content, String contact, LocalDateTime now) {
        jdbcClient.sql("""
                        INSERT INTO feedback (user_id, content, contact, status, created_at, updated_at)
                        VALUES (:userId, :content, :contact, 'PENDING', :now, :now)
                        """)
                .param("userId", userId)
                .param("content", content)
                .param("contact", contact)
                .param("now", Timestamp.valueOf(now))
                .update();
        return jdbcClient.sql("SELECT LAST_INSERT_ID()").query(Long.class).single();
    }

    public Optional<FeedbackView> findById(long id) {
        return jdbcClient.sql(SELECT + " WHERE f.id = :id")
                .param("id", id)
                .query(ROW_MAPPER)
                .optional();
    }

    public List<FeedbackView> findByUser(long userId) {
        return jdbcClient.sql(SELECT + " WHERE f.user_id = :userId ORDER BY f.created_at DESC, f.id DESC LIMIT 100")
                .param("userId", userId)
                .query(ROW_MAPPER)
                .list();
    }

    public List<FeedbackView> listAll() {
        return jdbcClient.sql(SELECT
                        + " ORDER BY CASE WHEN f.status = 'PENDING' THEN 0 ELSE 1 END, f.created_at DESC, f.id DESC LIMIT 200")
                .query(ROW_MAPPER)
                .list();
    }

    public int reply(long id, String reply, LocalDateTime now) {
        return jdbcClient.sql("""
                        UPDATE feedback
                        SET admin_reply = :reply, status = 'REPLIED', replied_at = :now, updated_at = :now
                        WHERE id = :id
                        """)
                .param("reply", reply)
                .param("now", Timestamp.valueOf(now))
                .param("id", id)
                .update();
    }
}
