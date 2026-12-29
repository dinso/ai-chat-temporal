package com.example.chat.workflow;

/** role is "user" or "assistant". */
public record ChatTurnMessage(String role, String content) {}
