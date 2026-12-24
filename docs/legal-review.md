# Texts pending lawyer review

When the lawyer signs a text off, record the date here. For the pages, also set `pendingReview: false`
at the top of the file, which removes the "Proiect" note.

| ID | Text | Where | Status |
|---|---|---|---|
| F1 | Consent checkbox | `infotel-serv-website/src/components/QuoteForm.astro` | Pending |
| P1 | Privacy policy, including cookies | `infotel-serv-website/src/pages/confidentialitate.md` | Verified, as confirmed by the owner on 24 December 2026. Two notes in [brackets] are still open |
| N1 | Legal notice | `infotel-serv-website/src/pages/informatii-legale.md` | Verified, as confirmed by the owner on 24 December 2026. The share capital is still missing |

## F1

> Sunt de acord ca Infotel Serv să folosească datele de mai sus ca să îmi răspundă, conform politicii
> de confidențialitate.

The box is required and never ticked in advance. The backend also rejects a request without it, so
every stored request had consent, and its `created_at` is when it was given.

## Facts the texts rely on

- Requests are deleted after 365 days (`QuoteRetentionJob`).
- The IP address is stored only as a salted hash (`IpHasher`), kept in memory for rate limiting for 10
  minutes (`QuoteRateLimiter`), and sent to Cloudflare for the spam check (`TurnstileClient`).
- Requests are emailed through Resend to a Yahoo and a Gmail inbox.
- The site and database run on a Hetzner cloud server in Helsinki. Hetzner says data at its EU locations
  is stored and processed only in the EU. Nightly database copies stay on that server for 7 days.

## Questions for the lawyer

1. Is consent the right legal basis, or steps before a contract (GDPR Art. 6(1)(b)), which would need
   no checkbox? The BirdYard site uses the second.
2. Business requests arrive in personal Yahoo and Gmail inboxes. Is that acceptable, or should they go
   to an address on the company's own domain?
3. Is 12 months proportionate for requests that don't become a contract?
4. Which transfer safeguard applies to each US provider? The page has a placeholder for it.
5. Must the site link to ANPC and the consumer dispute resolution (SAL) page?
