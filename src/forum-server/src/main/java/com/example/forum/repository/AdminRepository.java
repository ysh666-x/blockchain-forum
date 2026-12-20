package com.example.forum.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class AdminRepository {

    public record AdminRow(long id, String username, String passwordHash) {
    }

    public record AdminSessionRow(long adminId, LocalDateTime expiresAt) {
    }

    public record AdminUserRow(
            long id,
            String customerNo,
            String customerName,
            String role,
            Integer status,
            String walletAddress,
            LocalDateTime lastLoginAt,
            LocalDateTime createdAt,
            String inviteCode,
            Integer registered) {
    }

    private final JdbcClient jdbcClient;

    public AdminRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<AdminRow> findAdminByUsername(String username) {
        return jdbcClient.sql("SELECT id, username, password_hash FROM admin_account WHERE username = :username LIMIT 1")
                .param("username", username)
                .query((rs, rowNum) -> new AdminRow(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash")))
                .optional();
    }

    public Optional<AdminRow> findAdminById(long id) {
        return jdbcClient.sql("SELECT id, username, password_hash FROM admin_account WHERE id = :id")
                .param("id", id)
                .query((rs, rowNum) -> new AdminRow(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash")))
                .optional();
    }

    public void createSession(String token, long adminId, LocalDateTime createdAt, LocalDateTime expiresAt) {
        jdbcClient.sql("""
                        INSERT INTO admin_session (token, admin_id, created_at, expires_at)
                        VALUES (:token, :adminId, :createdAt, :expiresAt)
                        """)
                .param("token", token)
                .param("adminId", adminId)
                .param("createdAt", Timestamp.valueOf(createdAt))
                .param("expiresAt", Timestamp.valueOf(expiresAt))
                .update();
    }

    public Optional<AdminSessionRow> findSession(String token) {
        return jdbcClient.sql("SELECT admin_id, expires_at FROM admin_session WHERE token = :token")
                .param("token", token)
                .query((rs, rowNum) -> new AdminSessionRow(
                        rs.getLong("admin_id"),
                        rs.getObject("expires_at", LocalDateTime.class)))
                .optional();
    }

    public void deleteSession(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        jdbcClient.sql("DELETE FROM admin_session WHERE token = :token")
                .param("token", token)
                .update();
    }

    public List<AdminUserRow> listUsers() {
        return jdbcClient.sql("""
                        SELECT a.id, a.customer_no, a.customer_name, a.role, a.status,
                               a.wallet_address, a.last_login_at, a.created_at,
                               w.invite_code, w.registered
                        FROM customer_account a
                        LEFT JOIN customer_whitelist w ON w.customer_id = a.id
                        WHERE a.customer_no <> 'SYS-ADMIN'
                        ORDER BY a.id
                        """)
                .query((rs, rowNum) -> mapUser(rs))
                .list();
    }

    public Optional<AdminUserRow> findUserById(long id) {
        return jdbcClient.sql("""
                        SELECT a.id, a.customer_no, a.customer_name, a.role, a.status,
                               a.wallet_address, a.last_login_at, a.created_at,
                               w.invite_code, w.registered
                        FROM customer_account a
                        LEFT JOIN customer_whitelist w ON w.customer_id = a.id
                        WHERE a.id = :id
                        """)
                .param("id", id)
                .query((rs, rowNum) -> mapUser(rs))
                .optional();
    }

    private AdminUserRow mapUser(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new AdminUserRow(
                rs.getLong("id"),
                rs.getString("customer_no"),
                rs.getString("customer_name"),
                rs.getString("role"),
                (Integer) rs.getObject("status"),
                rs.getString("wallet_address"),
                rs.getObject("last_login_at", LocalDateTime.class),
                rs.getObject("created_at", LocalDateTime.class),
                rs.getString("invite_code"),
                (Integer) rs.getObject("registered"));
    }

    public int countCustomerNoExcluding(String customerNo, long excludeId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM customer_account WHERE customer_no = :no AND id <> :id")
                .param("no", customerNo)
                .param("id", excludeId)
                .query(Integer.class)
                .single();
    }

    public int countWalletExcluding(String walletAddress, long excludeId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM customer_account "
                        + "WHERE LOWER(wallet_address) = LOWER(:wallet) AND id <> :id")
                .param("wallet", walletAddress)
                .param("id", excludeId)
                .query(Integer.class)
                .single();
    }

    public int countWhitelistNameExcluding(String customerName, long excludeCustomerId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM customer_whitelist "
                        + "WHERE customer_name = :name AND customer_id <> :cid")
                .param("name", customerName)
                .param("cid", excludeCustomerId)
                .query(Integer.class)
                .single();
    }

    public void updateCustomerAccount(long id, String customerNo, String customerName, String role,
                                      int status, String walletAddress) {
        jdbcClient.sql("""
                        UPDATE customer_account
                        SET customer_no = :customerNo,
                            customer_name = :customerName,
                            role = :role,
                            status = :status,
                            wallet_address = :walletAddress,
                            password_hash = '',
                            login_name = :loginName
                        WHERE id = :id
                        """)
                .param("customerNo", customerNo)
                .param("customerName", customerName)
                .param("role", role)
                .param("status", status)
                .param("walletAddress", walletAddress)
                .param("loginName", "wallet_" + customerNo)
                .param("id", id)
                .update();
    }

    public void updateWhitelistByCustomerId(long customerId, String customerName, String inviteCode,
                                            int registered, LocalDateTime now) {
        jdbcClient.sql("""
                        UPDATE customer_whitelist
                        SET customer_name = :customerName,
                            invite_code = :inviteCode,
                            registered = :registered,
                            registered_at = CASE WHEN :registered = 1 THEN COALESCE(registered_at, :now) ELSE NULL END
                        WHERE customer_id = :customerId
                        """)
                .param("customerName", customerName)
                .param("inviteCode", inviteCode)
                .param("registered", registered)
                .param("now", Timestamp.valueOf(now))
                .param("customerId", customerId)
                .update();
    }

    public int countWhitelistName(String customerName) {
        return jdbcClient.sql("SELECT COUNT(*) FROM customer_whitelist WHERE customer_name = :name")
                .param("name", customerName)
                .query(Integer.class)
                .single();
    }

    public String nextCustomerNo() {
        Long max = jdbcClient.sql("SELECT COALESCE(MAX(CAST(SUBSTRING_INDEX(customer_no, '-', -1) AS UNSIGNED)), 0) "
                        + "FROM customer_account WHERE customer_no REGEXP '^CUST-2026-[0-9]+$'")
                .query(Long.class)
                .single();
        long next = (max == null ? 0L : max) + 1L;
        return String.format("CUST-2026-%04d", next);
    }

    public long insertCustomerAccount(String customerNo, String customerName, String role) {
        String loginName = "wl_" + customerNo;
        jdbcClient.sql("""
                        INSERT INTO customer_account
                            (customer_no, customer_name, login_name, password_hash, role, email, phone, wallet_address, status)
                        VALUES (:customerNo, :customerName, :loginName, '', :role, '', '', NULL, 1)
                        """)
                .param("customerNo", customerNo)
                .param("customerName", customerName)
                .param("loginName", loginName)
                .param("role", role)
                .update();
        return jdbcClient.sql("SELECT id FROM customer_account WHERE customer_no = :customerNo")
                .param("customerNo", customerNo)
                .query(Long.class)
                .single();
    }

    public void insertWhitelist(long customerId, String customerName, String inviteCode, LocalDateTime now) {
        jdbcClient.sql("""
                        INSERT INTO customer_whitelist (customer_id, customer_name, invite_code, registered, registered_at, created_at)
                        VALUES (:customerId, :customerName, :inviteCode, 0, NULL, :now)
                        """)
                .param("customerId", customerId)
                .param("customerName", customerName)
                .param("inviteCode", inviteCode)
                .param("now", Timestamp.valueOf(now))
                .update();
    }

    public int countWhitelistByCustomerId(long customerId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM customer_whitelist WHERE customer_id = :customerId")
                .param("customerId", customerId)
                .query(Integer.class)
                .single();
    }

    public void deleteCustomerCascade(long customerId, String walletAddress) {
        jdbcClient.sql("DELETE FROM reply_notification WHERE user_id = :id OR actor_id = :id")
                .param("id", customerId).update();
        jdbcClient.sql("DELETE FROM direct_message WHERE sender_id = :id OR receiver_id = :id")
                .param("id", customerId).update();
        jdbcClient.sql("DELETE FROM user_session WHERE user_id = :id")
                .param("id", customerId).update();
        if (walletAddress != null && !walletAddress.isBlank()) {
            jdbcClient.sql("DELETE FROM login_nonce WHERE LOWER(wallet_address) = LOWER(:wallet)")
                    .param("wallet", walletAddress).update();
        }
        jdbcClient.sql("DELETE FROM customer_whitelist WHERE customer_id = :id")
                .param("id", customerId).update();
        jdbcClient.sql("DELETE FROM customer_account WHERE id = :id")
                .param("id", customerId).update();
    }

    public int updateAllInviteCodes(String inviteCode) {
        return jdbcClient.sql("UPDATE customer_whitelist SET invite_code = :inviteCode")
                .param("inviteCode", inviteCode)
                .update();
    }
}
