package com.example.chat.conversation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    public record CreateRequest(@Size(max = 200) String title) {}

    public record RenameRequest(@NotBlank @Size(max = 200) String title) {}

    private final ConversationService conversations;

    public ConversationController(ConversationService conversations) {
        this.conversations = conversations;
    }

    @GetMapping
    public List<Conversation> list(@AuthenticationPrincipal Jwt jwt) {
        return conversations.list(userId(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Conversation create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody(required = false) CreateRequest body) {
        return conversations.create(userId(jwt), body == null ? null : body.title());
    }

    @GetMapping("/{id}")
    public Conversation get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return conversations.get(userId(jwt), id);
    }

    @PatchMapping("/{id}")
    public Conversation rename(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody RenameRequest body) {
        return conversations.rename(userId(jwt), id, body.title());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        conversations.delete(userId(jwt), id);
    }

    static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
