package com.example.chat.workflow;

/** Workflow inputs carry ids, not content: Temporal history stays small and the database stays the source of truth. */
public record ChatTurnInput(String conversationId, String userMessageId) {}
