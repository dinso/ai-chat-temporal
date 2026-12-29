import { useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from "react";

type Props = { disabled: boolean; onSend: (text: string) => void };

export default function Composer({ disabled, onSend }: Props) {
  const [text, setText] = useState("");
  const ref = useRef<HTMLTextAreaElement>(null);

  // Grow with content, up to a cap.
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    el.style.height = "auto";
    el.style.height = `${Math.min(el.scrollHeight, 220)}px`;
  }, [text]);

  function submit(e?: FormEvent) {
    e?.preventDefault();
    const trimmed = text.trim();
    if (!trimmed || disabled) return;
    onSend(trimmed);
    setText("");
  }

  function onKeyDown(e: KeyboardEvent<HTMLTextAreaElement>) {
    if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing) {
      e.preventDefault();
      submit();
    }
  }

  return (
    <form className="composer" onSubmit={submit}>
      <label htmlFor="composer-input" className="sr-only">Message</label>
      <textarea id="composer-input" ref={ref} rows={1} value={text} maxLength={8000}
                placeholder="Write a message. Shift+Enter for a new line."
                onChange={(e) => setText(e.target.value)} onKeyDown={onKeyDown} />
      <button className="primary" type="submit" disabled={disabled || text.trim() === ""}>Send</button>
    </form>
  );
}
