# Builds the static site and serves it with Caddy, which also forwards /api to the backend.
FROM node:24-slim AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
# Both end up in the public pages, so neither is a secret.
ARG SITE_URL
ARG PUBLIC_TURNSTILE_SITE_KEY
RUN npm run build

FROM caddy:2.11-alpine
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv
