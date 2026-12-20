package com.example.forum.repository;

import com.example.forum.dto.ReportView;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ReportRepository {

    private static final RowMapper<ReportView> ROW_MAPPER = (rs, rowNum) -> new ReportView(
            rs.getLong("id"),
            rs.getString("target_type"),
            rs.getLong("post_id"),
            rs.getObject("comment_id") == null ? null : rs.getLong("comment_id"),
            rs.getLong("reporter_id"),
            rs.getString("reporter_name"),
            rs.getString("reason"),
            rs.getString("detail"),
            rs.getString("status"),
            rs.getObject("created_at", LocalDateTime.class),
            rs.getObject("handled_at", LocalDateTime.class)
    );

    private final JdbcClient jdbcClient;

    public ReportRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public long insert(String targetType, long postId, Long commentId, long reporterId,
                       String reason, String detail, LocalDateTime now) {
        jdbcClient.sql("""
                        INSERT INTO content_report
                            (target_type, post_id, comment_id, reporter_id, reason, detail, status, created_at)
                        VALUES (:targetType, :postId, :commentId, :reporterId, :reason, :detail, 'PENDING', :now)
                        """)
                .param("targetType", targetType)
                .param("postId", postId)
                .param("commentId", commentId)
                .param("reporterId", reporterId)
                .param("reason", reason)
                .param("detail", detail)
                .param("now", Timestamp.valueOf(now))
                .update();
        return jdbcClient.sql("SELECT LAST_INSERT_ID()").query(Long.class).single();
    }

    public Optional<ReportView> findById(long id) {
        return jdbcClient.sql("""
                        SELECT r.id, r.target_type, r.post_id, r.comment_id, r.reporter_id,
                               COALESCE(a.customer_name, '未知用户') AS reporter_name,
                               r.reason, r.detail, r.status, r.created_at, r.handled_at
                        FROM content_report r
                        LEFT JOIN customer_account a ON a.id = r.reporter_id
                        WHERE r.id = :id
                        """)
                .param("id", id)
                .query(ROW_MAPPER)
                .optional();
    }

    public List<ReportView> listAll() {
        return jdbcClient.sql("""
                        SELECT r.id, r.target_type, r.post_id, r.comment_id, r.reporter_id,
                               COALESCE(a.customer_name, '未知用户') AS reporter_name,
                               r.reason, r.detail, r.status, r.created_at, r.handled_at
                        FROM content_report r
                        LEFT JOIN customer_account a ON a.id = r.reporter_id
                        ORDER BY CASE WHEN r.status = 'PENDING' THEN 0 ELSE 1 END,
                                 r.created_at DESC, r.id DESC
                        LIMIT 200
                        """)
                .query(ROW_MAPPER)
                .list();
    }

    public int updateStatus(long id, String status, LocalDateTime handledAt) {
        return jdbcClient.sql("""
                        UPDATE content_report
                        SET status = :status, handled_at = :handledAt
                        WHERE id = :id
                        """)
                .param("status", status)
                .param("handledAt", Timestamp.valueOf(handledAt))
                .param("id", id)
                .update();
    }
}
