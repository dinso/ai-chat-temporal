package com.example.chat.workflow;

import com.example.chat.chat.ChatMessage;
import com.example.chat.chat.MessageRepository;
import com.example.chat.config.AppProperties;
import com.example.chat.conversation.ConversationRepository;
import io.temporal.spring.boot.ActivityImpl;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

@Component
@ActivityImpl(taskQueues = TaskQueues.CHAT)
public class ChatActivitiesImpl implements ChatActivities {

    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final AppProperties props;
    private final ChatClient chatClient;

    public ChatActivitiesImpl(MessageRepository messages, ConversationRepository conversations,
                              AppProperties props, ChatClient.Builder chatClientBuilder) {
        this.messages = messages;
        this.conversations = conversations;
        this.props = props;
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public List<ChatTurnMessage> loadHistory(String conversationId) {
        return messages.lastN(UUID.fromString(conversationId), props.chat().historyLimit()).stream()
            .map(m -> new ChatTurnMessage(m.role(), m.content()))
            .toList();
    }

    @Override
    public String generateReply(List<ChatTurnMessage> history) {
        List<Message> prompt = history.stream().map(ChatActivitiesImpl::toSpringAiMessage).toList();
        String reply = chatClient.prompt()
            .system(props.chat().systemPrompt())
            .messages(prompt)
            .call()
            .content();
        if (reply == null || reply.isBlank()) {
            throw new IllegalStateException("The model returned an empty response");
        }
        return reply;
    }

    @Override
    public String saveAssistantMessage(String conversationId, String replyToMessageId, String content) {
        UUID cid = UUID.fromString(conversationId);
        ChatMessage saved = messages.insertAssistantReply(cid, UUID.fromString(replyToMessageId), content);
        conversations.touch(cid);
        return saved.id().toString();
    }

    private static Message toSpringAiMessage(ChatTurnMessage m) {
        return "assistant".equals(m.role())
            ? AssistantMessage.builder().content(m.content()).build()
            : UserMessage.builder().text(m.content()).build();
    }
}
