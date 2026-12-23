// @ts-check
import { defineConfig } from 'astro/config';

// The Spring Boot backend (backend/) listens on 8090 in development.
// Forwarding /api through the dev and preview servers keeps the site and the
// API on one origin locally, the same way a reverse proxy does in production,
// so the backend needs no CORS configuration.
const backend = process.env.BACKEND_URL ?? 'http://localhost:8090';
const proxy = { '/api': { target: backend, changeOrigin: true } };

export default defineConfig({
  // TODO before launch: the real domain. Used for canonical links, the sitemap and robots.txt.
  // ".example" is a reserved name that nobody can own (docs/before-launch.md).
  site: 'https://infotelserv.example',
  vite: {
    server: { proxy },
    preview: { proxy },
  },
});
