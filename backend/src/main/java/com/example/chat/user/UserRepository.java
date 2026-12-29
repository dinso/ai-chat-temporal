package com.example.chat.user;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private static final RowMapper<User> MAPPER = (rs, i) -> new User(
        rs.getObject("id", UUID.class),
        rs.getString("email"),
        rs.getString("password_hash"),
        rs.getObject("created_at", OffsetDateTime.class));

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Throws DuplicateKeyException if the email is already registered. */
    public User insert(String email, String passwordHash) {
        return jdbc.sql("""
                INSERT INTO users (email, password_hash) VALUES (:email, :hash)
                RETURNING id, email, password_hash, created_at
                """)
            .param("email", email)
            .param("hash", passwordHash)
            .query(MAPPER)
            .single();
    }

    public Optional<User> findByEmail(String email) {
        return jdbc.sql("SELECT id, email, password_hash, created_at FROM users WHERE email = :email")
            .param("email", email)
            .query(MAPPER)
            .optional();
    }

    public Optional<User> findById(UUID id) {
        return jdbc.sql("SELECT id, email, password_hash, created_at FROM users WHERE id = :id")
            .param("id", id)
            .query(MAPPER)
            .optional();
    }
}
