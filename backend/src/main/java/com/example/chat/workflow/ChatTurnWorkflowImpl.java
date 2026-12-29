package com.example.chat.workflow;

import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.spring.boot.WorkflowImpl;
import io.temporal.workflow.Workflow;
import java.time.Duration;
import java.util.List;

/**
 * One chat turn: load history -> call the model -> save the reply.
 * Workflow code must be deterministic: no I/O, no clocks, no randomness. Everything
 * non-deterministic happens inside activities.
 */
@WorkflowImpl(taskQueues = TaskQueues.CHAT)
public class ChatTurnWorkflowImpl implements ChatTurnWorkflow {

    /** Database steps: fast, safe to retry aggressively. */
    private final ChatActivities db = Workflow.newActivityStub(
        ChatActivities.class,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofSeconds(10))
            .setRetryOptions(RetryOptions.newBuilder()
                .setInitialInterval(Duration.ofMillis(500))
                .setMaximumAttempts(5)
                .build())
            .build());

    /** Model call: slow, costs money, so fewer attempts and a longer timeout. */
    private final ChatActivities llm = Workflow.newActivityStub(
        ChatActivities.class,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofSeconds(90))
            .setRetryOptions(RetryOptions.newBuilder()
                .setInitialInterval(Duration.ofSeconds(2))
                .setBackoffCoefficient(2.0)
                .setMaximumAttempts(3)
                .build())
            .build());

    @Override
    public ChatTurnResult run(ChatTurnInput input) {
        List<ChatTurnMessage> history = db.loadHistory(input.conversationId());
        String reply = llm.generateReply(history);
        String assistantMessageId = db.saveAssistantMessage(input.conversationId(), input.userMessageId(), reply);
        return new ChatTurnResult(assistantMessageId);
    }
}
