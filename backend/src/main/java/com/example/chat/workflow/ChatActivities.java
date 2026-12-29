package com.example.chat.workflow;

import io.temporal.activity.ActivityInterface;
import java.util.List;

@ActivityInterface
public interface ChatActivities {

    /** The most recent messages of the conversation, oldest first. */
    List<ChatTurnMessage> loadHistory(String conversationId);

    /** Calls the model through Spring AI and returns the reply text. */
    String generateReply(List<ChatTurnMessage> history);

    /** Idempotent: safe to retry. Returns the id of the saved assistant message. */
    String saveAssistantMessage(String conversationId, String replyToMessageId, String content);
}
