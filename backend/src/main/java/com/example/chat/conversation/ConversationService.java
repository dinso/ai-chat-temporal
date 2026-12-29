package com.example.chat.conversation;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ConversationService {

    public static final String DEFAULT_TITLE = "New chat";

    private final ConversationRepository repo;

    public ConversationService(ConversationRepository repo) {
        this.repo = repo;
    }

    public Conversation create(UUID userId, String title) {
        String effective = (title == null || title.isBlank()) ? DEFAULT_TITLE : title.strip();
        return repo.insert(userId, effective);
    }

    public List<Conversation> list(UUID userId) {
        return repo.listByUser(userId);
    }

    public Conversation get(UUID userId, UUID id) {
        return repo.find(userId, id).orElseThrow(ConversationService::notFound);
    }

    public Conversation rename(UUID userId, UUID id, String title) {
        return repo.rename(userId, id, title.strip()).orElseThrow(ConversationService::notFound);
    }

    public void delete(UUID userId, UUID id) {
        if (!repo.delete(userId, id)) {
            throw notFound();
        }
    }

    public static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found.");
    }
}
