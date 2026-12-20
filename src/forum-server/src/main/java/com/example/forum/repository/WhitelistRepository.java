package com.example.forum.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class WhitelistRepository {

    public record WhitelistRow(long id, long customerId, String customerName, String inviteCode, int registered) {
    }

    private final JdbcClient jdbcClient;

    public WhitelistRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<WhitelistRow> findMatch(String name, String inviteCode) {
        return jdbcClient.sql("""
                        SELECT id, customer_id, customer_name, invite_code, registered
                        FROM customer_whitelist
                        WHERE customer_name = :name AND invite_code = :inviteCode
                        LIMIT 1
                        """)
                .param("name", name)
                .param("inviteCode", inviteCode)
                .query((rs, rowNum) -> new WhitelistRow(
                        rs.getLong("id"),
                        rs.getLong("customer_id"),
                        rs.getString("customer_name"),
                        rs.getString("invite_code"),
                        rs.getInt("registered")))
                .optional();
    }

    public int markRegistered(long id, LocalDateTime at) {
        return jdbcClient.sql("""
                        UPDATE customer_whitelist
                        SET registered = 1, registered_at = :at
                        WHERE id = :id AND registered = 0
                        """)
                .param("at", Timestamp.valueOf(at))
                .param("id", id)
                .update();
    }
}
