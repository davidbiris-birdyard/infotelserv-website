# Infotel Serv website

`infotel-serv-website/` (Astro static site), `backend/` (Spring Boot quote API, Postgres). How to run
and test: `README.md`. The architecture follows the sibling project `../BirdYardWebsite`.

## Rules

- `prototype/index.html` is the approved design. The site must look and behave like it; don't edit it.
  Intended differences: the form really sends, the legal links in the footer, the skip link.
- The site's text is in Romanian, with correct diacritics (ș and ț with comma, not cedilla).
- `ServiceType` and `Timeline` in the backend match `serviceOptions` and `timelineOptions` in
  `infotel-serv-website/src/data/site.ts`. Change both together.
- No new third-party request, tracking, retention change or logged personal data without updating the
  privacy policy (`src/pages/confidentialitate.md`).
- Production fails closed: a missing secret stops the backend from starting. No secrets in the repository.
- Text in [square brackets] is a placeholder. Never invent real details; they're listed in
  `docs/before-launch.md`.

## Commits

Never add `Co-Authored-By` or any other Claude attribution to commits or pull requests.
