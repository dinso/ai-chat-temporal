import { useState } from "react";
import { Link } from "react-router-dom";
import type { Conversation } from "../api";

type Props = {
  conversations: Conversation[];
  activeId: string | undefined;
  email: string;
  open: boolean;
  onNew: () => void;
  onDelete: (id: string) => void;
  onLogout: () => void;
  onNavigate: () => void;
};

export default function Sidebar({ conversations, activeId, email, open, onNew, onDelete, onLogout, onNavigate }: Props) {
  const [confirmingId, setConfirmingId] = useState<string | null>(null);

  return (
    <aside className={`sidebar${open ? " open" : ""}`} aria-label="Conversations">
      <button className="primary new-chat" onClick={onNew}>New chat</button>

      <nav className="conv-list">
        {conversations.length === 0 && <p className="empty">No conversations yet.</p>}
        {conversations.map((c) => (
          <div key={c.id} className={`conv${c.id === activeId ? " active" : ""}`}>
            {confirmingId === c.id ? (
              <div className="confirm">
                <span>Delete this chat?</span>
                <button className="danger" onClick={() => { setConfirmingId(null); onDelete(c.id); }}>Delete</button>
                <button onClick={() => setConfirmingId(null)}>Keep</button>
              </div>
            ) : (
              <>
                <Link to={`/c/${c.id}`} onClick={onNavigate} title={c.title}>{c.title}</Link>
                <button className="icon" aria-label={`Delete ${c.title}`} onClick={() => setConfirmingId(c.id)}>×</button>
              </>
            )}
          </div>
        ))}
      </nav>

      <div className="account">
        <span title={email}>{email}</span>
        <button onClick={onLogout}>Sign out</button>
      </div>
    </aside>
  );
}
