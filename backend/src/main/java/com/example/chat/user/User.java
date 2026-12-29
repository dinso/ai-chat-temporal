package com.example.chat.user;

import java.time.OffsetDateTime;
import java.util.UUID;

public record User(UUID id, String email, String passwordHash, OffsetDateTime createdAt) {}
