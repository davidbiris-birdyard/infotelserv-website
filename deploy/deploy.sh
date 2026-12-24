#!/usr/bin/env bash
# Puts a version of the site on the server. From this repository, in Git Bash:
#
#   bash deploy/deploy.sh root@SERVER            the latest version of main
#   bash deploy/deploy.sh root@SERVER COMMIT     another version, for example to go back
#
# The version must have passed the tests on GitHub, which then publishes its images.
set -euo pipefail
cd "$(dirname "$0")/.."

server=${1:?Usage: bash deploy/deploy.sh root@SERVER [COMMIT]}
git fetch --quiet origin
version=$(git rev-parse --verify "${2:-origin/main}^{commit}")
echo "Deploying $(git log -1 --format='%h, %s' "$version")"

# The setup files come from the same version as the images.
git archive "$version" deploy | ssh "$server" 'mkdir -p /opt/infotel-serv && tar -x -C /opt/infotel-serv'

ssh "$server" bash -s -- "$version" <<'REMOTE'
set -euo pipefail
cd /opt/infotel-serv/deploy

if [ ! -f .env ]; then
  (umask 077; sed -e "s/^DB_PASSWORD=$/DB_PASSWORD=$(openssl rand -hex 32)/" \
    -e "s/^CONTACT_IP_SALT=$/CONTACT_IP_SALT=$(openssl rand -hex 32)/" .env.example > .env)
fi
missing=$(grep -E '^[A-Z_]+=$' .env | tr -d = | tr '\n' ' ' || true)
if [ -n "$missing" ]; then
  echo "Not started. Fill in ${missing}on the server, then run this again:"
  echo "  nano /opt/infotel-serv/deploy/.env"
  exit 1
fi

compose() { docker compose --env-file .env --env-file "$release" -f compose.prod.yaml "$@"; }
release=release.new.env
echo "IMAGE_TAG=$1" > "$release"
if ! compose pull --quiet --policy missing; then
  echo "The images could not be downloaded (the reason is above). The running site was not touched."
  echo "Usually GitHub has not finished testing this version, or the server is not signed in:"
  echo "  docker login ghcr.io -u davidbiris-birdyard"
  exit 1
fi

# From here on, release.env names the version that runs.
[ ! -f release.env ] || cp release.env release.previous.env
mv "$release" release.env
release=release.env
if ! compose up -d --remove-orphans --wait --wait-timeout 300; then
  compose logs --tail 40
  echo "This version did not start properly."
  [ ! -f release.previous.env ] || echo "The one before it: $(cut -d= -f2 release.previous.env)"
  exit 1
fi

# Keeps the images of recent versions, so going back is quick.
docker image prune --all --force --filter until=720h > /dev/null
compose ps --format 'table {{.Service}}\t{{.Status}}'
REMOTE
echo "Done"
