#!/usr/bin/env bash
# Prepares a new Ubuntu 24.04 server: updates, Docker, firewall, SSH with keys only, swap and nightly
# database backups. Safe to run again. From this repository, in Git Bash:
#
#   ssh root@SERVER 'bash -s' < deploy/server-setup.sh
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive

# A function, so that the whole script has arrived before anything runs: the programs it starts could
# otherwise read the rest of it as their input.
main() {

[ "$(id -u)" = 0 ] || { echo "Run it as root" >&2; exit 1; }
. /etc/os-release
[ "$ID" = ubuntu ] || { echo "Made for Ubuntu, this is $ID" >&2; exit 1; }

# Without a key, turning passwords off would lock everyone out.
if ! grep -qE '^(ssh|ecdsa|sk)-' /root/.ssh/authorized_keys 2>/dev/null; then
  echo "Root has no SSH key on this server. Add one first (ssh-copy-id), then run this again." >&2
  exit 1
fi

echo "== Updates"
apt-get update -q
apt-get upgrade -yq -o Dpkg::Options::=--force-confold
apt-get install -yq ca-certificates curl openssl ufw unattended-upgrades

echo "== Docker"
if [ ! -f /etc/apt/sources.list.d/docker.list ]; then
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $VERSION_CODENAME stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -q
fi
apt-get install -yq docker-ce docker-ce-cli containerd.io docker-compose-plugin
systemctl enable --now docker

echo "== Automatic updates, with a restart at 04:30 when one is needed"
cat > /etc/apt/apt.conf.d/20auto-upgrades <<'EOF'
APT::Periodic::Update-Package-Lists "1";
APT::Periodic::Unattended-Upgrade "1";
EOF
cat > /etc/apt/apt.conf.d/52infotel-serv <<'EOF'
Unattended-Upgrade::Origins-Pattern { "origin=Docker,label=Docker CE"; };
Unattended-Upgrade::Automatic-Reboot "true";
Unattended-Upgrade::Automatic-Reboot-Time "04:30";
EOF

echo "== Swap"
if systemd-detect-virt --quiet --container; then
  echo "Skipped: a container uses its host's swap"
elif [ -z "$(swapon --show --noheadings)" ]; then
  fallocate -l 2G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi
echo 'vm.swappiness=10' > /etc/sysctl.d/60-infotel-serv.conf
sysctl -q -p /etc/sysctl.d/60-infotel-serv.conf || true

echo "== SSH with keys only"
cat > /etc/ssh/sshd_config.d/00-infotel-serv.conf <<'EOF'
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin prohibit-password
EOF
mkdir -p /run/sshd
sshd -t
systemctl try-reload-or-restart ssh

echo "== Firewall"
# Docker opens the site's own ports (80 and 443) past ufw. Nothing else publishes a port.
ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443
ufw --force enable

echo "== Logs kept for at most 30 days"
# They hold the addresses of blocked connections and sign-in attempts. The privacy policy promises this.
mkdir -p /etc/systemd/journald.conf.d
cat > /etc/systemd/journald.conf.d/infotel-serv.conf <<'EOF'
[Journal]
MaxFileSec=1week
MaxRetentionSec=3week
EOF
systemctl restart systemd-journald
# Weekly files, the current one and 3 older ones: 28 days.
for name in rsyslog ufw wtmp btmp; do
  [ -f "/etc/logrotate.d/$name" ] || continue
  sed -i -E 's/^([[:space:]]*)(daily|weekly|monthly)$/\1weekly/; s/^([[:space:]]*)rotate [0-9]+$/\1rotate 3/; /^[[:space:]]*minsize /d' "/etc/logrotate.d/$name"
done
logrotate --debug /etc/logrotate.conf > /dev/null 2>&1

echo "== Nightly database backup"
cat > /etc/systemd/system/infotel-serv-backup.service <<'EOF'
[Unit]
Description=Back up the Infotel Serv database
After=docker.service
ConditionPathExists=/opt/infotel-serv/deploy/release.env

[Service]
Type=oneshot
ExecStart=/usr/bin/bash /opt/infotel-serv/deploy/backup.sh
EOF
cat > /etc/systemd/system/infotel-serv-backup.timer <<'EOF'
[Unit]
Description=Back up the Infotel Serv database every night

[Timer]
OnCalendar=*-*-* 03:15:00
Persistent=true

[Install]
WantedBy=timers.target
EOF
systemctl daemon-reload
systemctl enable --now infotel-serv-backup.timer

install -d -m 0750 /opt/infotel-serv
echo
echo "The server is ready. Next: bash deploy/deploy.sh root@SERVER"
}
main < /dev/null
