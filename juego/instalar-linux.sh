#!/bin/bash
# El Ghetto 507: instala el servidor en Ubuntu o Debian. Uso: sudo bash instalar-linux.sh ghetto507.htspanama.net
set -e; D=${1:-ghetto507.htspanama.net}; A=$(cd "$(dirname "$0")" && pwd); [ "$(id -u)" = 0 ] || { echo "Córrelo con sudo"; exit 1; }
command -v node >/dev/null && [ "$(node -p 'process.versions.node.split(".")[0]')" -ge 18 ] || { echo "Instala Node 18 o más nuevo: https://nodejs.org"; exit 1; }
command -v caddy >/dev/null || { apt-get update; apt-get install -y caddy || { echo "Instala Caddy: https://caddyserver.com/docs/install"; exit 1; }; }
cd "$A"; npm install --omit=dev --no-audit --no-fund; [ -f config.json ] || sed "s#https://ghetto507.htspanama.net#https://$D#" config.ejemplo.json > config.json
id ghetto507 >/dev/null 2>&1 || useradd -r -s /usr/sbin/nologin ghetto507; mkdir -p datos; chown -R ghetto507 datos config.json; chmod 600 config.json
cat > /etc/systemd/system/ghetto507.service <<X
[Unit]
Description=El Ghetto 507
After=network.target
[Service]
WorkingDirectory=$A
Environment=PORT=8080
ExecStart=$(command -v node) servidor.js
Restart=always
User=ghetto507
[Install]
WantedBy=multi-user.target
X
grep -q "^$D " /etc/caddy/Caddyfile 2>/dev/null || printf '\n%s {\n  encode gzip\n  reverse_proxy 127.0.0.1:8080\n}\n' "$D" >> /etc/caddy/Caddyfile
systemctl daemon-reload; systemctl enable --now ghetto507; systemctl restart ghetto507 caddy; sleep 4; curl -fsS http://127.0.0.1:8080/api/estado && echo && echo "Listo: https://$D"
