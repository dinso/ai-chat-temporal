package com.example.chat.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Chat chat) {

    public record Jwt(String secret, Duration ttl) {}

    public record Chat(int historyLimit, String systemPrompt) {}
}
