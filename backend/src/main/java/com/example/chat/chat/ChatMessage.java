package com.example.chat.chat;

import java.time.OffsetDateTime;
import java.util.UUID;

/** A persisted message. Named ChatMessage to avoid clashing with Spring AI's Message. */
public record ChatMessage(UUID id, UUID conversationId, String role, String content, OffsetDateTime createdAt) {}
