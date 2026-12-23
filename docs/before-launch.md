# Before launch

What is still missing before the site can go live.

## From Infotel Serv

| What | Where it goes |
|---|---|
| Legal name, CUI, Trade Register number, address, share capital | `company` in `src/data/site.ts`, and `src/pages/confidentialitate.md` and `informatii-legale.md` |
| Response time, for "Te sunăm în […]" | `responseTime` in `src/data/site.ts` |
| Real projects: name, town, year, photo, and the client's permission | `projects` in `src/data/site.ts` |
| Real reviews, and the clients' permission | `reviews` in `src/data/site.ts` |
| Photos for the "Companii" and "Rezidențial" cards | `src/components/Services.astro` |
| Facebook page address (it currently opens facebook.com itself) | `facebook` in `src/data/site.ts` |
| Confirmation of "20+ ani", "400+ lucrări" and "100% lucrări cu garanție" | `src/components/Hero.astro` |
| The domain | `site` in `astro.config.mjs` |

When no placeholder is left, this finds nothing: `git grep -nE "\[[A-ZĂÂÎȘȚa-zăâîșț. ,:]+\]" -- infotel-serv-website/src/data infotel-serv-website/src/pages/*.md`

## Accounts and settings

- **Cloudflare Turnstile**, for the domain: site key as `PUBLIC_TURNSTILE_SITE_KEY` when building the
  site, secret as `TURNSTILE_SECRET` on the backend.
- **Resend**, with the domain verified (SPF, DKIM, DMARC): `RESEND_API_KEY` and `CONTACT_FROM`.
- **Who gets the requests**: `CONTACT_NOTIFY_TO=ihosd@yahoo.com,iarinaihos@gmail.com`
- **Database and salt**: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `CONTACT_IP_SALT`.

## Legal

- A lawyer reviews the texts in `docs/legal-review.md`.
- Data processing agreements with Cloudflare, Resend and the hosting provider.

## Hosting (not built yet)

- An EU server with a reverse proxy that serves `dist/`, forwards `/api` to port 8080, sets
  `X-Forwarded-For`, serves `404.html` with a 404 status, and adds HTTPS and security headers.
  Port 8081 stays private.
- Database backups kept for at most 30 days, as the privacy policy says.
