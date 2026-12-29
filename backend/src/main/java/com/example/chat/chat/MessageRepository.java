package com.example.chat.chat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class MessageRepository {

    private static final String COLUMNS = "id, conversation_id, role, content, created_at";

    private static final RowMapper<ChatMessage> MAPPER = (rs, i) -> new ChatMessage(
        rs.getObject("id", UUID.class),
        rs.getObject("conversation_id", UUID.class),
        rs.getString("role"),
        rs.getString("content"),
        rs.getObject("created_at", OffsetDateTime.class));

    private final JdbcClient jdbc;

    public MessageRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public ChatMessage insertUserMessage(UUID conversationId, String content) {
        return jdbc.sql("""
                INSERT INTO messages (conversation_id, role, content) VALUES (:c, 'user', :content)
                RETURNING""" + " " + COLUMNS)
            .param("c", conversationId)
            .param("content", content)
            .query(MAPPER)
            .single();
    }

    /**
     * Idempotent: if a reply to this user message already exists (an activity retry), the
     * existing row is returned and nothing new is inserted.
     */
    public ChatMessage insertAssistantReply(UUID conversationId, UUID replyToMessageId, String content) {
        jdbc.sql("""
                INSERT INTO messages (conversation_id, role, content, reply_to_message_id)
                VALUES (:c, 'assistant', :content, :r)
                ON CONFLICT (reply_to_message_id) DO NOTHING
                """)
            .param("c", conversationId)
            .param("content", content)
            .param("r", replyToMessageId)
            .update();
        return jdbc.sql("SELECT " + COLUMNS + " FROM messages WHERE reply_to_message_id = :r")
            .param("r", replyToMessageId)
            .query(MAPPER)
            .single();
    }

    public Optional<ChatMessage> findById(UUID id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM messages WHERE id = :id")
            .param("id", id)
            .query(MAPPER)
            .optional();
    }

    public List<ChatMessage> listByConversation(UUID conversationId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM messages WHERE conversation_id = :c ORDER BY seq")
            .param("c", conversationId)
            .query(MAPPER)
            .list();
    }

    /** The most recent {@code limit} messages, returned oldest first. */
    public List<ChatMessage> lastN(UUID conversationId, int limit) {
        return jdbc.sql("""
                SELECT id, conversation_id, role, content, created_at FROM (
                    SELECT id, conversation_id, role, content, created_at, seq
                    FROM messages WHERE conversation_id = :c ORDER BY seq DESC LIMIT :limit
                ) recent ORDER BY seq
                """)
            .param("c", conversationId)
            .param("limit", limit)
            .query(MAPPER)
            .list();
    }
}
