package com.example.forum.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class AuthRepository {

    public record NonceRow(long id, String nonce, String message, LocalDateTime expiresAt, int used) {
    }

    public record SessionRow(long userId, LocalDateTime expiresAt) {
    }

    private final JdbcClient jdbcClient;

    public AuthRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void createNonce(String walletAddress, String nonce, String message,
                            LocalDateTime expiresAt, LocalDateTime createdAt) {
        jdbcClient.sql("DELETE FROM login_nonce WHERE wallet_address = :wallet AND used = 0")
                .param("wallet", walletAddress)
                .update();
        jdbcClient.sql("""
                        INSERT INTO login_nonce (wallet_address, nonce, message, expires_at, used, created_at)
                        VALUES (:wallet, :nonce, :message, :expiresAt, 0, :createdAt)
                        """)
                .param("wallet", walletAddress)
                .param("nonce", nonce)
                .param("message", message)
                .param("expiresAt", Timestamp.valueOf(expiresAt))
                .param("createdAt", Timestamp.valueOf(createdAt))
                .update();
    }

    public Optional<NonceRow> findLatestUnused(String walletAddress) {
        return jdbcClient.sql("""
                        SELECT id, nonce, message, expires_at, used
                        FROM login_nonce
                        WHERE wallet_address = :wallet AND used = 0
                        ORDER BY id DESC
                        LIMIT 1
                        """)
                .param("wallet", walletAddress)
                .query((rs, rowNum) -> new NonceRow(
                        rs.getLong("id"),
                        rs.getString("nonce"),
                        rs.getString("message"),
                        rs.getObject("expires_at", LocalDateTime.class),
                        rs.getInt("used")))
                .optional();
    }

    public int markNonceUsed(long id) {
        return jdbcClient.sql("UPDATE login_nonce SET used = 1 WHERE id = :id AND used = 0")
                .param("id", id)
                .update();
    }

    public void createSession(String token, long userId, LocalDateTime createdAt, LocalDateTime expiresAt) {
        jdbcClient.sql("""
                        INSERT INTO user_session (token, user_id, created_at, expires_at)
                        VALUES (:token, :userId, :createdAt, :expiresAt)
                        """)
                .param("token", token)
                .param("userId", userId)
                .param("createdAt", Timestamp.valueOf(createdAt))
                .param("expiresAt", Timestamp.valueOf(expiresAt))
                .update();
    }

    public Optional<SessionRow> findSession(String token) {
        return jdbcClient.sql("SELECT user_id, expires_at FROM user_session WHERE token = :token")
                .param("token", token)
                .query((rs, rowNum) -> new SessionRow(
                        rs.getLong("user_id"),
                        rs.getObject("expires_at", LocalDateTime.class)))
                .optional();
    }

    public void deleteSession(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        jdbcClient.sql("DELETE FROM user_session WHERE token = :token")
                .param("token", token)
                .update();
    }
}
