package com.example.chat.conversation;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ConversationRepository {

    private static final String COLUMNS = "id, title, created_at, updated_at";

    private static final RowMapper<Conversation> MAPPER = (rs, i) -> new Conversation(
        rs.getObject("id", UUID.class),
        rs.getString("title"),
        rs.getObject("created_at", OffsetDateTime.class),
        rs.getObject("updated_at", OffsetDateTime.class));

    private final JdbcClient jdbc;

    public ConversationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Conversation insert(UUID userId, String title) {
        return jdbc.sql("INSERT INTO conversations (user_id, title) VALUES (:u, :t) RETURNING " + COLUMNS)
            .param("u", userId)
            .param("t", title)
            .query(MAPPER)
            .single();
    }

    public List<Conversation> listByUser(UUID userId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM conversations WHERE user_id = :u ORDER BY updated_at DESC")
            .param("u", userId)
            .query(MAPPER)
            .list();
    }

    /** Ownership is part of the lookup: another user's conversation looks exactly like a missing one. */
    public Optional<Conversation> find(UUID userId, UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM conversations WHERE id = :id AND user_id = :u")
            .param("id", id)
            .param("u", userId)
            .query(MAPPER)
            .optional();
    }

    public Optional<Conversation> rename(UUID userId, UUID id, String title) {
        return jdbc.sql("""
                UPDATE conversations SET title = :t, updated_at = now()
                WHERE id = :id AND user_id = :u
                RETURNING""" + " " + COLUMNS)
            .param("t", title)
            .param("id", id)
            .param("u", userId)
            .query(MAPPER)
            .optional();
    }

    public boolean delete(UUID userId, UUID id) {
        return jdbc.sql("DELETE FROM conversations WHERE id = :id AND user_id = :u")
            .param("id", id)
            .param("u", userId)
            .update() > 0;
    }

    public void touch(UUID id) {
        jdbc.sql("UPDATE conversations SET updated_at = now() WHERE id = :id")
            .param("id", id)
            .update();
    }

    public void setTitleIfDefault(UUID id, String defaultTitle, String newTitle) {
        jdbc.sql("UPDATE conversations SET title = :new WHERE id = :id AND title = :def")
            .param("new", newTitle)
            .param("id", id)
            .param("def", defaultTitle)
            .update();
    }
}
