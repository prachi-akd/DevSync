#!/usr/bin/env bash
# Installs SecureAPI on an Amazon Linux 2023 / Ubuntu EC2 instance from a source checkout.
# Run from the repository root:  sudo deploy/install.sh
# Prerequisites: Java 21, Node.js 20+, Nginx (see docs/DEPLOYMENT-AWS.md).
set -euo pipefail

[ "$(id -u)" -eq 0 ] || { echo "run as root (sudo)"; exit 1; }
REPO="$(cd "$(dirname "$0")/.." && pwd)"
RUN_USER="${SUDO_USER:-root}"

echo "== Building backend (as $RUN_USER)"
sudo -u "$RUN_USER" bash -c "cd '$REPO' && ./mvnw -q -B -DskipTests package"

echo "== Building frontend"
sudo -u "$RUN_USER" bash -c "cd '$REPO/frontend' && npm ci --no-audit --no-fund && npm run build"

echo "== Installing files"
id secureapi >/dev/null 2>&1 || useradd --system --home /opt/secureapi --shell /usr/sbin/nologin secureapi
install -d -o root -g root -m 755 /opt/secureapi /var/www/secureapi
install -d -o secureapi -g secureapi -m 700 /var/lib/secureapi
install -d -o root -g root -m 700 /etc/secureapi
install -m 644 "$REPO"/secureapi-scanner/target/secureapi-scanner-*.jar /opt/secureapi/secureapi-scanner.jar
install -m 644 "$REPO"/secureapi-target-api/target/secureapi-target-api-*.jar /opt/secureapi/secureapi-target-api.jar
rm -rf /var/www/secureapi/*
cp -r "$REPO"/frontend/dist/. /var/www/secureapi/

for f in scanner target; do
  if [ ! -f "/etc/secureapi/$f.env" ]; then
    install -m 600 "$REPO/deploy/env/$f.env.example" "/etc/secureapi/$f.env"
    echo "   created /etc/secureapi/$f.env from the example: EDIT THE SECRETS before starting"
  fi
done

install -m 644 "$REPO"/deploy/systemd/secureapi-*.service /etc/systemd/system/
if [ -d /etc/nginx/conf.d ] && [ ! -f /etc/nginx/conf.d/secureapi.conf ]; then
  install -m 644 "$REPO/deploy/nginx/secureapi.conf" /etc/nginx/conf.d/secureapi.conf
  echo "   installed /etc/nginx/conf.d/secureapi.conf: set server_name and certificates"
fi
systemctl daemon-reload

cat <<'EOF'
== Done. Next steps:
   1. Edit /etc/secureapi/scanner.env and /etc/secureapi/target.env
   2. sudo systemctl enable --now secureapi-target secureapi-scanner
   3. sudo nginx -t && sudo systemctl reload nginx
   4. curl -s http://127.0.0.1:8080/api/health
EOF
