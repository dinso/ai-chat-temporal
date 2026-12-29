import { useCallback, useEffect, useRef, useState, type KeyboardEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { api, ApiError, type ChatMessage, type Conversation } from "../api";
import { useAuth } from "../auth";
import Composer from "../components/Composer";
import MessageList from "../components/MessageList";
import Sidebar from "../components/Sidebar";

export default function ChatPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { user, logout } = useAuth();

  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [renaming, setRenaming] = useState(false);
  const [draftTitle, setDraftTitle] = useState("");
  // When we create a conversation and navigate to it, its messages are already in local state.
  const skipLoadFor = useRef<string | null>(null);

  const active = conversations.find((c) => c.id === id);

  const refreshConversations = useCallback(async () => {
    setConversations(await api.listConversations());
  }, []);

  useEffect(() => {
    refreshConversations().catch(() => setError("Could not load your conversations."));
  }, [refreshConversations]);

  useEffect(() => {
    setError(null);
    setRenaming(false);
    if (!id) {
      setMessages([]);
      return;
    }
    if (skipLoadFor.current === id) {
      skipLoadFor.current = null;
      return;
    }
    let cancelled = false;
    api
      .listMessages(id)
      .then((list) => !cancelled && setMessages(list))
      .catch((err) => {
        if (cancelled) return;
        if (err instanceof ApiError && err.status === 404) navigate("/", { replace: true });
        else setError("Could not load this conversation.");
      });
    return () => {
      cancelled = true;
    };
  }, [id, navigate]);

  async function handleSend(text: string) {
    setError(null);
    setSending(true);
    let conversationId = id;
    try {
      if (!conversationId) {
        const created = await api.createConversation();
        conversationId = created.id;
        skipLoadFor.current = created.id;
        setConversations((prev) => [created, ...prev]);
        navigate(`/c/${created.id}`, { replace: true });
      }
      const optimistic: ChatMessage = {
        id: `pending-${Date.now()}`,
        conversationId,
        role: "user",
        content: text,
        createdAt: new Date().toISOString(),
      };
      setMessages((prev) => [...prev, optimistic]);

      const { userMessage, assistantMessage } = await api.sendMessage(conversationId, text);
      setMessages((prev) => [...prev.filter((m) => m.id !== optimistic.id), userMessage, assistantMessage]);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Could not reach the server.");
      // The user's message is saved server-side even when the assistant fails. Re-sync with it.
      if (conversationId) api.listMessages(conversationId).then(setMessages).catch(() => {});
    } finally {
      setSending(false);
      refreshConversations().catch(() => {});
    }
  }

  async function handleDelete(conversationId: string) {
    try {
      await api.deleteConversation(conversationId);
      setConversations((prev) => prev.filter((c) => c.id !== conversationId));
      if (conversationId === id) navigate("/", { replace: true });
    } catch {
      setError("Could not delete that conversation.");
    }
  }

  async function commitRename() {
    const title = draftTitle.trim();
    setRenaming(false);
    if (!id || !title || title === active?.title) return;
    try {
      const updated = await api.renameConversation(id, title);
      setConversations((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
    } catch {
      setError("Could not rename the conversation.");
    }
  }

  function onTitleKey(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === "Enter") void commitRename();
    if (e.key === "Escape") setRenaming(false);
  }

  return (
    <div className="shell">
      <Sidebar
        conversations={conversations}
        activeId={id}
        email={user?.email ?? ""}
        open={sidebarOpen}
        onNew={() => { navigate("/"); setSidebarOpen(false); }}
        onDelete={handleDelete}
        onLogout={logout}
        onNavigate={() => setSidebarOpen(false)}
      />

      <main className="main">
        <header className="topbar">
          <button className="menu" aria-label="Toggle conversation list" onClick={() => setSidebarOpen((o) => !o)}>☰</button>
          {id && active ? (
            renaming ? (
              <input className="title-edit" autoFocus value={draftTitle} maxLength={200} aria-label="Conversation title"
                     onChange={(e) => setDraftTitle(e.target.value)} onKeyDown={onTitleKey} onBlur={() => void commitRename()} />
            ) : (
              <button className="title" title="Rename" onClick={() => { setDraftTitle(active.title); setRenaming(true); }}>
                {active.title}
              </button>
            )
          ) : (
            <span className="title static">New chat</span>
          )}
        </header>

        {!id && messages.length === 0 ? (
          <div className="blank">
            <h1>What do you want to work on?</h1>
            <p>Your conversations are saved to your account.</p>
          </div>
        ) : (
          <MessageList messages={messages} pending={sending} />
        )}

        {error && <p className="banner error" role="alert">{error}</p>}
        <Composer disabled={sending} onSend={handleSend} />
      </main>
    </div>
  );
}
