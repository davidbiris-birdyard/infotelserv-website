#!/usr/bin/env bash
# Builds and starts the production setup on this machine with throwaway data, checks it from the
# outside, and removes it again. Needs Docker. Used by CI and by hand:
#
#   bash deploy/smoke-test.sh          (KEEP=1 leaves it running at http://localhost:4380)
set -uo pipefail
cd "$(dirname "$0")" || exit 1

SITE=http://localhost:4380
compose() {
  docker compose --env-file local-test.env -f compose.prod.yaml -f compose.local-test.yaml "$@"
}

work=$(mktemp -d)
cleanup() {
  rm -rf "$work"
  [ "${KEEP:-}" = 1 ] || compose down --volumes --remove-orphans >/dev/null 2>&1
}
trap cleanup EXIT

failures=0
check() { # check <description> <expected> <actual>
  if [ "$2" = "$3" ]; then
    echo "ok    $1"
  else
    echo "FAIL  $1: expected '$2', got '$3'"
    failures=$((failures + 1))
  fi
}
status() { curl -s -o /dev/null -m 20 -w '%{http_code}' "$@"; }
header() { # header <name> <curl arguments...>
  local name=$1
  shift
  curl -s -o /dev/null -m 20 -D - "$@" | tr -d '\r' | grep -i "^$name:" | cut -d' ' -f2-
}
sql() { compose exec -T db psql -U site -d site -tAc "$1" | tr -d '\r'; }
post_quote() { status -X POST -H 'Content-Type: application/json' --data-binary "@$1" "${@:2}" "$SITE/api/quote"; }

compose build || exit 1
compose up -d --wait --wait-timeout 240 || { compose logs --tail 60; exit 1; }

echo "Pages"
check "home page" 200 "$(status $SITE/)"
check "privacy page" 200 "$(status $SITE/confidentialitate/)"
check "legal page" 200 "$(status $SITE/informatii-legale/)"
check "sitemap" 200 "$(status $SITE/sitemap.xml)"
check "unknown page has status 404" 404 "$(status $SITE/nu-exista)"
check "unknown page shows the 404 page" 1 "$(curl -s $SITE/nu-exista | grep -c 'Pagina nu există\.')"
check "pages contain no inline scripts" 0 \
  "$(curl -s $SITE/ | grep -oE '<script[^>]*>' | grep -vcE 'src=|application/ld\+json')"
asset=$(curl -s $SITE/ | grep -oE '/_astro/[^"]+\.js' | head -1)
check "hashed files are cached for good" "public, max-age=31536000, immutable" "$(header cache-control "$SITE$asset")"
check "pages are revalidated" no-cache "$(header cache-control $SITE/)"
check "video supports seeking" 206 "$(status -H 'Range: bytes=0-99' "$SITE$(curl -s $SITE/ | grep -oE '/_astro/hero[^"]+\.mp4' | head -1)")"

echo "Headers"
for path in / /nu-exista /api/quote; do
  check "$path has a content security policy" 1 "$(header content-security-policy "$SITE$path" | grep -c "default-src 'none'")"
  check "$path has HSTS" "max-age=31536000" "$(header strict-transport-security "$SITE$path")"
  check "$path has nosniff" nosniff "$(header x-content-type-options "$SITE$path")"
  check "$path hides the server name" "" "$(header server "$SITE$path")"
  check "$path can be kept out of search engines" noindex "$(header x-robots-tag "$SITE$path")"
done

echo "Quote form"
cat > "$work/valid.json" <<'JSON'
{"services":["AUTOMATIC_GATE"],"name":"Test","phone":"0745 000 000","email":"test@example.com",
 "city":"Zalău","timeline":"ASAP","consent":true,"turnstileToken":"XXXX.DUMMY.TOKEN.XXXX"}
JSON
sed 's/"consent":true/"consent":false/' "$work/valid.json" > "$work/no-consent.json"
head -c 200000 /dev/zero | tr '\0' x > "$work/huge.json"
check "a valid request is accepted" 202 "$(post_quote "$work/valid.json")"
check "and is saved" 1 "$(sql 'select count(*) from quote_request')"
check "a request without consent is refused" 400 "$(post_quote "$work/no-consent.json")"
check "a huge request is refused" 413 "$(post_quote "$work/huge.json")"
for _ in 1 2 3 4 5; do post_quote "$work/valid.json" -H "X-Forwarded-For: 203.0.113.$RANDOM" >/dev/null; done
check "a made-up X-Forwarded-For does not avoid the rate limit" 429 \
  "$(post_quote "$work/valid.json" -H 'X-Forwarded-For: 203.0.113.99')"

echo "Exposure"
check "only the web server publishes ports" web \
  "$(compose ps --format '{{.Service}} {{.Ports}}' | grep -- '->' | cut -d' ' -f1 | sort -u | tr '\n' ' ' | sed 's/ $//')"
check "the health check is not reachable through the site" 404 "$(status $SITE/actuator/health)"
check "the backend does not run as root" app "$(compose exec -T backend whoami | tr -d '\r')"
check "the web server cannot reach the database" no \
  "$(compose exec -T web nc -w 2 db 5432 </dev/null >/dev/null 2>&1 && echo yes || echo no)"

echo "Database"
compose up -d --force-recreate --wait db >/dev/null 2>&1
rows=$(sql 'select count(*) from quote_request')
check "requests survive a new database container" yes "$([ "${rows:-0}" -gt 0 ] && echo yes || echo no)"
BACKUP_DIR="$work" DB_CONTAINER="$(compose ps -q db)" bash backup.sh
compose exec -T db createdb -U site restored
compose exec -T db pg_restore -U site -d restored < "$(ls "$work"/site-*.dump)"
check "a backup can be restored" "$rows" \
  "$(compose exec -T db psql -U site -d restored -tAc 'select count(*) from quote_request' | tr -d '\r')"

echo "Backend stopped"
compose stop backend >/dev/null 2>&1
check "the pages still work" 200 "$(status $SITE/)"
check "the form gets an error, not a page" 502 "$(post_quote "$work/valid.json")"
check "the error log has no visitor address or browser" 0 \
  "$(compose logs web 2>&1 | grep -cE 'remote_ip|client_ip|User-Agent')"
check "the error is still logged" yes \
  "$([ "$(compose logs web 2>&1 | grep -c '"status":502')" -gt 0 ] && echo yes || echo no)"

echo "HTTPS"
SITE_SCHEME="" compose up -d --no-deps web >/dev/null 2>&1
https() { status -k --resolve localhost:4343:127.0.0.1 "$@"; }
for _ in $(seq 1 20); do [ "$(https https://localhost:4343/)" = 200 ] && break; sleep 1; done
check "the site answers over HTTPS" 200 "$(https https://localhost:4343/)"
check "HTTP redirects to HTTPS" "308 https://localhost/x" \
  "$(status $SITE/x) $(header location $SITE/x)"
check "www redirects to the plain domain" "https://localhost/x" \
  "$(header location -k --resolve www.localhost:4343:127.0.0.1 https://www.localhost:4343/x)"
[ "${KEEP:-}" = 1 ] && compose up -d >/dev/null 2>&1

echo
if [ "$failures" -gt 0 ]; then
  compose logs --tail 40
  echo "$failures check(s) failed"
  exit 1
fi
echo "All checks passed"
