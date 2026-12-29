package com.example.chat.workflow;

public final class TaskQueues {
    private TaskQueues() {}

    /** Must match spring.temporal.workers[].task-queue in application.yml. */
    public static final String CHAT = "chat-queue";
}
