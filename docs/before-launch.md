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

These go into `/opt/infotel-serv/deploy/.env` on the server; `deploy/.env.example` explains each one.
The rest of that file is filled in already or generated on the server.

- **Cloudflare Turnstile** and **Resend** (`mail.infotelserv.ro`): done, both keys are on the server.
- Delete the full-access Resend key that was used for the setup.

## Legal

- A lawyer reviews the texts in `docs/legal-review.md`.
- Data processing agreements with Cloudflare, Resend and the hosting provider.

## Hosting

The production setup is ready (`deploy/`, see the README) and tested on every push. Still to do:

- The server exists: Hetzner CPX02 in Helsinki, Ubuntu 24.04, `77.42.43.18`, without Hetzner's backups.
  The nightly database copies are on that same server, so if it is lost, only the notification emails
  still have the requests.
- DNS is done (`deploy/dns-web-records.txt`, `deploy/dns-email-records.txt`). Keep the web records on
  "DNS only": Cloudflare's proxy would see all visitor traffic, which the privacy policy doesn't mention.
- RoTLD still has to verify the domain owner's details ("Validare date").
- The site runs at https://infotelserv.ro with `ROBOTS=noindex`, which keeps search engines away. Send one
  real request and check that it arrives in both inboxes. At launch, change it to `ROBOTS=all` in `.env`
  and deploy again.
- An uptime check that alerts someone.
- Then update the privacy policy's hosting placeholders. The setup keeps no access log, and its error
  log leaves out visitors' addresses; the provider's own logs still need checking.
