import { useEffect, useRef } from "react";
import ReactMarkdown from "react-markdown";
import type { ChatMessage } from "../api";

type Props = { messages: ChatMessage[]; pending: boolean };

export default function MessageList({ messages, pending }: Props) {
  const endRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ block: "end" });
  }, [messages, pending]);

  return (
    <div className="messages">
      <div className="thread">
        {messages.map((m) => (
          <article key={m.id} className={`msg ${m.role}`}>
            {m.role === "assistant" ? <ReactMarkdown>{m.content}</ReactMarkdown> : <p>{m.content}</p>}
          </article>
        ))}
        {pending && (
          <p className="thinking" role="status" aria-live="polite">Thinking…</p>
        )}
        <div ref={endRef} />
      </div>
    </div>
  );
}
