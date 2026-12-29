import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// In dev, /api is proxied to the Spring Boot backend, so the browser sees one origin (no CORS setup).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: process.env.VITE_API_TARGET ?? "http://localhost:8080",
        changeOrigin: true,
        // Chat turns wait on the LLM; don't let the dev proxy cut them off.
        timeout: 180_000,
        proxyTimeout: 180_000,
      },
    },
  },
});
