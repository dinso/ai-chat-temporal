import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError } from "../api";
import { useAuth } from "../auth";

export default function AuthPage({ mode }: { mode: "login" | "register" }) {
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const isLogin = mode === "login";

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    if (!isLogin && password.length < 8) {
      setError("Use at least 8 characters for the password.");
      return;
    }
    setBusy(true);
    try {
      await (isLogin ? login(email, password) : register(email, password));
      navigate("/", { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Could not reach the server. Is the backend running?");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth">
      <form className="auth-card" onSubmit={onSubmit}>
        <h1>{isLogin ? "Sign in" : "Create your account"}</h1>

        <label htmlFor="email">Email</label>
        <input id="email" type="email" autoComplete="email" required autoFocus
               value={email} onChange={(e) => setEmail(e.target.value)} />

        <label htmlFor="password">Password</label>
        <input id="password" type="password" required minLength={isLogin ? undefined : 8}
               autoComplete={isLogin ? "current-password" : "new-password"}
               value={password} onChange={(e) => setPassword(e.target.value)} />
        {!isLogin && <p className="hint">At least 8 characters.</p>}

        {error && <p className="error" role="alert">{error}</p>}

        <button className="primary" type="submit" disabled={busy}>
          {busy ? "Working…" : isLogin ? "Sign in" : "Create account"}
        </button>

        <p className="switch">
          {isLogin ? (
            <>New here? <Link to="/register">Create an account</Link></>
          ) : (
            <>Already registered? <Link to="/login">Sign in</Link></>
          )}
        </p>
      </form>
    </main>
  );
}
