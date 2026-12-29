package com.example.chat.conversation;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Conversation(UUID id, String title, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
