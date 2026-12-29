# Chat starter: Spring AI + Temporal + React

A traditional chat app built the way the later modules will need it: Spring owns the API, Temporal runs each chat turn as a durable workflow, Spring AI talks to the model.

```
React (Vite) --/api--> Spring Boot --start workflow--> Temporal --> worker (same Spring app)
                          |                                           |- activity: load history   -> Postgres
                          |                                           |- activity: generate reply -> Spring AI -> LLM
                          +-- Postgres (Flyway) <---------------------+- activity: save reply (idempotent)
```

## Setup

Prerequisites: Java 25, Maven, Node 20+, Docker.

```bash
cp .env.example .env            # set OPENAI_API_KEY (or the Ollama values), keep APP_JWT_SECRET 32+ chars
mkdir -p .temporal-data
docker compose up -d            # Postgres :5432, Temporal :7233, Temporal UI http://localhost:8233
cd backend
set -a; source ../.env; set +a
```

## Run

```bash
cd backend
set -a
source ../.env
set +a
mvn spring-boot:run             # Flyway runs the migrations on startup
```
```bash
cd frontend
npm install
npm run dev                     # http://localhost:5173
```

Register, start a chat, then open the Temporal UI and look at the `chat-turn-<messageId>` workflow: each step, its retries and its timings are there.

## API

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/register` | `{email, password}` returns `{token, user}` |
| POST | `/api/auth/login` | same response |
| GET | `/api/auth/me` | current user |
| GET / POST | `/api/conversations` | list / create (`{title?}`) |
| GET / PATCH / DELETE | `/api/conversations/{id}` | PATCH body `{title}` |
| GET | `/api/conversations/{id}/messages` | oldest first |
| POST | `/api/conversations/{id}/messages` | `{content}` returns `{userMessage, assistantMessage}` |

Errors are RFC 9457 problem JSON; the UI shows `detail`.

## Design decisions worth knowing

- **Database is the source of truth.** The API saves the user message before starting the workflow. Workflow inputs are ids only, so Temporal history stays small.
- **Two activity stubs, two policies.** Database steps get short timeouts and up to 5 attempts; the model call gets 90 s and 3 attempts. The OpenAI client also retries internally, so tune the two layers together later.
- **Idempotent save.** `messages.reply_to_message_id` is UNIQUE and the insert uses `ON CONFLICT DO NOTHING`, so a retried activity cannot create a second reply.
- **One workflow per user message** (`chat-turn-<messageId>`), which also blocks accidental double-starts.
- **The request waits for the workflow.** Simple, and fine with virtual threads. Temporal does not stream tokens. For streaming, keep the workflow, let the activity publish tokens to Redis pub/sub or Postgres LISTEN/NOTIFY, and serve them to the browser over SSE.
- **Auth** is email and password (BCrypt), HS256 JWT in `localStorage`, 12 h expiry, no refresh tokens. That is fine for learning; before real use consider httpOnly cookies, rate limiting on login, and email verification.
- **Model provider** is any OpenAI-compatible endpoint (`OPENAI_BASE_URL`). Swapping to Bedrock or Anthropic later means changing the starter dependency and properties, not the activity code.

## Where Python is actually needed

Spring AI plus Temporal cover orchestration, tool calling, structured output, MCP, RAG plumbing and memory. Reach for Python when you need:

1. **Eval tooling:** DeepEval, Ragas, and most red-teaming libraries are Python.
2. **Model work:** fine-tuning (Unsloth, TRL). Serving (vLLM) is just an OpenAI-compatible URL that Spring already calls.
3. **Python-only libraries:** document parsing and OCR (Docling), rerankers and local embedding models (sentence-transformers).

Integration pattern: a Python Temporal worker polls the same task queue (or a new one) and implements those activities; the Java workflow calls them by activity name. No HTTP glue needed.

## Next steps (matching the plan)

1. Phase 0: add token and cost logging per call, structured output for one endpoint.
2. Phase 1: OpenTelemetry + Langfuse tracing and a first eval set, run in CI.
3. Tests: Temporal's `TestWorkflowEnvironment` for the workflow, Testcontainers for the repositories.
