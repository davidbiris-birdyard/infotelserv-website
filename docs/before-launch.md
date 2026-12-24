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

When no placeholder is left, this finds nothing: `git grep -nE "\[[A-ZĂÂÎȘȚa-zăâîșț. ,:]+\]" -- infotel-serv-website/src/data infotel-serv-website/src/pages/*.md`

## Accounts and settings

All of these go into `deploy/.env` on the server; `deploy/.env.example` explains each one.

- **Cloudflare Turnstile**: the widget exists and its site key is filled in; the secret is still needed.
- **Resend**: `mail.infotelserv.ro` is verified (`deploy/dns-email-records.txt`). Still needed: a key that
  can only send, used by the server alone.
- **Who gets the requests**: `CONTACT_NOTIFY_TO=ihosd@yahoo.com,iarinaihos@gmail.com`
- **Database** address, user and password, and a random `CONTACT_IP_SALT`.

## Legal

- A lawyer reviews the texts in `docs/legal-review.md`.
- Data processing agreements with Cloudflare, Resend and the hosting provider.

## Hosting

The production setup is ready (`deploy/`, see the README) and tested on every push. Still to do, once
a provider is chosen:

- An EU server with Docker, open to the internet on ports 80 and 443 only, plus SSH with keys only
  and automatic security updates.
- A Postgres database that the internet can't reach, with TLS, and backups kept for at most 30 days,
  as the privacy policy says.
- DNS records for `infotelserv.ro` and `www`, pointing to the server (A, and AAAA if it has IPv6). The
  domain is registered at RoTLD and its DNS is at Cloudflare. Keep these records on "DNS only":
  Cloudflare's proxy would see all visitor traffic, which the privacy policy doesn't mention.
- RoTLD still has to verify the domain owner's details ("Validare date").
- A first run that search engines can't see, then one real request that arrives in both inboxes.
- An uptime check that alerts someone.
- Then update the privacy policy's hosting placeholders. The setup keeps no access log, and its error
  log leaves out visitors' addresses; the provider's own logs still need checking.
