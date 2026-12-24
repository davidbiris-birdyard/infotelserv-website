# Infotel Serv website

| Folder | What it is |
|---|---|
| `infotel-serv-website/` | The website: Astro, static pages |
| `backend/` | The quote form's API: Spring Boot, Java 21, Postgres |
| `deploy/` | Local database, and the production setup with its test |
| `docs/` | What's needed before launch, legal review list, accessibility results |
| `prototype/` | The original design. The reference for the look: don't edit it |

## Run it locally

Needs Node 22+, Java 21 and Docker Desktop. Use a separate terminal for the backend and the website.

```powershell
docker compose -f deploy/compose.dev.yaml up -d --wait
```

```powershell
cd backend; $env:SPRING_PROFILES_ACTIVE='dev'; .\mvnw.cmd spring-boot:run
```

```powershell
cd infotel-serv-website; npm install; npm run dev -- --port 4322
```

Open http://localhost:4322. In the `dev` profile the spam check uses Cloudflare's test keys and
emails are only logged, never sent. The requests are saved in the local database:

```powershell
docker compose -f deploy/compose.dev.yaml exec db psql -U site -d site -c "select * from quote_request"
```

| Port | Used by |
|---|---|
| 4322 | Website |
| 8090 / 8091 | Backend / its health check (8080 / 8081 outside the `dev` profile) |
| 5433 | Postgres |

## Change the content

- Projects, reviews, company details, response time: `infotel-serv-website/src/data/site.ts`
- Names, phone numbers and emails: `infotel-serv-website/src/data/contacts.ts`. The legal pages
  (`src/pages/*.md`) repeat Dorel's.
- Photos: put them in `infotel-serv-website/src/assets/media/`, import them in `site.ts`, and remove
  `demo: true` so the "Poză demonstrativă" label goes away.

## Test and build

```powershell
cd backend; .\mvnw.cmd test
```

```powershell
cd infotel-serv-website; $env:PUBLIC_TURNSTILE_SITE_KEY='<site key>'; npm run build
```

The backend tests need Docker running. The website build refuses to run without a Turnstile site
key, so the form can't be published unprotected. The backend's production settings are listed at the
top of `backend/src/main/resources/application.yaml`; it refuses to start if one is missing.

GitHub runs the backend tests and the production setup's test on every push to main and
every pull request (`.github/workflows/ci.yml`). Dependabot proposes updates weekly.

## Production

`deploy/compose.prod.yaml` runs three containers, sized for a server with 1 GB of memory: Caddy, which
serves the site over HTTPS and forwards `/api` to the backend, the backend, and Postgres. Only Caddy
is reachable from outside. GitHub builds the images after the tests pass on `main`.

### A new server (once)

It needs Ubuntu 24.04, an SSH key for `root`, and DNS for the domain and `www` pointing to it. In Git
Bash, from this folder:

```bash
ssh root@SERVER 'bash -s' < deploy/server-setup.sh
```

This installs Docker, the firewall, swap, automatic security updates and a nightly database backup,
and turns off SSH passwords.

The published images are public, so the server needs no GitHub sign-in. If they are ever made private,
create a [classic token](https://github.com/settings/tokens/new?scopes=read:packages&description=infotelserv-server)
that can only read packages, and enter it when this asks for a password:

```bash
ssh -t root@SERVER docker login ghcr.io -u davidbiris-birdyard
```

### Deploying

```bash
bash deploy/deploy.sh root@SERVER            # the latest version of main
bash deploy/deploy.sh root@SERVER COMMIT     # another version, for example to go back
```

The first time, it creates `/opt/infotel-serv/deploy/.env` on the server and says which settings to
fill in there. A new version stops the form for up to a minute while the backend restarts.

### Backups

The server saves the database every night in `/var/backups/infotel-serv` and keeps 7 copies.
`deploy/backup.sh` explains how to restore one.

### Testing the setup

On your own machine, with throwaway data and test keys (Git Bash, with Docker running):

```bash
bash deploy/smoke-test.sh
```
