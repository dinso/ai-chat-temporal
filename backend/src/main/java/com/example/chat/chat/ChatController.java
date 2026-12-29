package com.example.chat.chat;

import com.example.chat.conversation.ConversationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations/{conversationId}/messages")
public class ChatController {

    public record SendRequest(@NotBlank @Size(max = 8000) String content) {}

    public record SendResponse(ChatMessage userMessage, ChatMessage assistantMessage) {}

    private final ChatService chat;
    private final ConversationService conversations;
    private final MessageRepository messages;

    public ChatController(ChatService chat, ConversationService conversations, MessageRepository messages) {
        this.chat = chat;
        this.conversations = conversations;
        this.messages = messages;
    }

    @GetMapping
    public List<ChatMessage> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId) {
        conversations.get(UUID.fromString(jwt.getSubject()), conversationId); // 404 unless owned
        return messages.listByConversation(conversationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SendResponse send(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                             @Valid @RequestBody SendRequest body) {
        return chat.send(UUID.fromString(jwt.getSubject()), conversationId, body.content());
    }
}
