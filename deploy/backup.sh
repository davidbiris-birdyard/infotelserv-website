#!/usr/bin/env bash
# Saves a copy of the database. The server runs it every night (deploy/server-setup.sh) and keeps the
# last 7. The privacy policy allows at most 30 days, counting the hosting provider's own backups.
#
# To restore one (this replaces what is in the database):
#   docker exec -i infotel-serv-db-1 pg_restore -U site -d site --clean --if-exists < FILE
# Then delete again any request whose owner asked for that after the copy was made.
set -euo pipefail
umask 077

dir=${BACKUP_DIR:-/var/backups/infotel-serv}
container=${DB_CONTAINER:-infotel-serv-db-1}
file="$dir/site-$(date -u +%Y-%m-%d-%H%M%S).dump"

mkdir -p "$dir"
trap 'rm -f "$file.part"' EXIT
docker exec "$container" pg_dump -U site -Fc site > "$file.part"
mv "$file.part" "$file"

find "$dir" -name 'site-*.dump' -mtime +6 -delete
echo "Saved $file ($(stat -c %s "$file") bytes)"
