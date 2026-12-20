package com.example.forum.repository;

import com.example.forum.model.CustomerAccount;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class UserRepository {

    private static final String COLUMNS =
            "id, customer_no, customer_name, login_name, role, wallet_address, status, created_at";

    private static final RowMapper<CustomerAccount> ROW_MAPPER = (rs, rowNum) -> new CustomerAccount(
            rs.getLong("id"),
            rs.getString("customer_no"),
            rs.getString("customer_name"),
            rs.getString("login_name"),
            rs.getString("role"),
            rs.getString("wallet_address"),
            (Integer) rs.getObject("status"),
            rs.getObject("created_at", LocalDateTime.class)
    );

    private final JdbcClient jdbcClient;

    public UserRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public Optional<CustomerAccount> findById(long id) {
        return jdbcClient.sql("SELECT " + COLUMNS + " FROM customer_account WHERE id = :id")
                .param("id", id)
                .query(ROW_MAPPER)
                .optional();
    }

    public Optional<CustomerAccount> findByWalletAddress(String address) {
        if (address == null || address.isBlank()) {
            return Optional.empty();
        }
        return jdbcClient.sql("SELECT " + COLUMNS + " FROM customer_account "
                        + "WHERE LOWER(wallet_address) = LOWER(:address) LIMIT 1")
                .param("address", address.trim())
                .query(ROW_MAPPER)
                .optional();
    }

    public List<CustomerAccount> findAllById(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(","));
        return jdbcClient.sql("SELECT " + COLUMNS + " FROM customer_account WHERE id IN (" + placeholders + ")")
                .params(ids.toArray())
                .query(ROW_MAPPER)
                .list();
    }

    public int bindWallet(long id, String walletAddress, LocalDateTime at) {
        return jdbcClient.sql("""
                        UPDATE customer_account
                        SET wallet_address = :walletAddress,
                            password_hash = '',
                            status = 1,
                            last_login_at = :at
                        WHERE id = :id AND wallet_address IS NULL
                        """)
                .param("walletAddress", walletAddress)
                .param("at", Timestamp.valueOf(at))
                .param("id", id)
                .update();
    }

    public int updateLastLogin(long id, LocalDateTime at) {
        return jdbcClient.sql("UPDATE customer_account SET last_login_at = :at WHERE id = :id")
                .param("at", Timestamp.valueOf(at))
                .param("id", id)
                .update();
    }
}
