CREATE TABLE conversations (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title      VARCHAR(200) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_conversations_user_updated ON conversations (user_id, updated_at DESC);

CREATE TABLE messages (
    id                  UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    -- seq gives a stable, gap-tolerant ordering even when two rows share a timestamp
    seq                 BIGINT      GENERATED ALWAYS AS IDENTITY,
    conversation_id     UUID        NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    role                VARCHAR(16) NOT NULL CHECK (role IN ('user', 'assistant')),
    content             TEXT        NOT NULL,
    -- An assistant message points at the user message it answers. The UNIQUE constraint makes
    -- the "save reply" Temporal activity idempotent: a retried activity cannot insert a second reply.
    reply_to_message_id UUID        UNIQUE REFERENCES messages (id) ON DELETE CASCADE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_messages_conversation_seq ON messages (conversation_id, seq);
