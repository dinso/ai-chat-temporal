package com.example.chat.workflow;

import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

@WorkflowInterface
public interface ChatTurnWorkflow {

    @WorkflowMethod
    ChatTurnResult run(ChatTurnInput input);
}
