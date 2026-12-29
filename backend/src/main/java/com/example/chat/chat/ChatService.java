package com.example.chat.chat;

import com.example.chat.chat.ChatController.SendResponse;
import com.example.chat.conversation.ConversationRepository;
import com.example.chat.conversation.ConversationService;
import com.example.chat.workflow.ChatTurnInput;
import com.example.chat.workflow.ChatTurnResult;
import com.example.chat.workflow.ChatTurnWorkflow;
import com.example.chat.workflow.TaskQueues;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowException;
import io.temporal.client.WorkflowOptions;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final int TITLE_MAX = 60;

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final WorkflowClient workflowClient;

    public ChatService(ConversationRepository conversations, MessageRepository messages, WorkflowClient workflowClient) {
        this.conversations = conversations;
        this.messages = messages;
        this.workflowClient = workflowClient;
    }

    /**
     * Saves the user's message, runs one chat turn as a Temporal workflow, and returns both messages.
     * The HTTP request waits for the workflow; see README for the streaming upgrade path.
     */
    public SendResponse send(UUID userId, UUID conversationId, String content) {
        conversations.find(userId, conversationId).orElseThrow(ConversationService::notFound);

        ChatMessage userMessage = messages.insertUserMessage(conversationId, content.strip());
        conversations.touch(conversationId);
        conversations.setTitleIfDefault(conversationId, ConversationService.DEFAULT_TITLE, titleFrom(content));

        ChatTurnWorkflow workflow = workflowClient.newWorkflowStub(
            ChatTurnWorkflow.class,
            WorkflowOptions.newBuilder()
                .setTaskQueue(TaskQueues.CHAT)
                // One workflow per user message: a duplicate start for the same message is rejected.
                .setWorkflowId("chat-turn-" + userMessage.id())
                .setWorkflowExecutionTimeout(Duration.ofMinutes(5))
                .build());

        try {
            ChatTurnResult result = workflow.run(
                new ChatTurnInput(conversationId.toString(), userMessage.id().toString()));
            ChatMessage reply = messages.findById(UUID.fromString(result.assistantMessageId()))
                .orElseThrow(() -> new IllegalStateException("Assistant message missing after workflow success"));
            return new SendResponse(userMessage, reply);
        } catch (WorkflowException e) {
            log.error("Chat turn failed for message {}", userMessage.id(), e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The assistant couldn't respond. Your message was saved; try sending again.");
        }
    }

    private static String titleFrom(String content) {
        String oneLine = content.strip().replaceAll("\\s+", " ");
        return oneLine.length() <= TITLE_MAX ? oneLine : oneLine.substring(0, TITLE_MAX - 1) + "…";
    }
}
