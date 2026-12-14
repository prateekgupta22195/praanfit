#!/usr/bin/env bash
# Run on the server. Safe to run again.
#   - nginx: restart it if it crashes.
#   - backend: Docker restarts crashed containers but not hung ones, so a timer
#     restarts the backend when its health check reports unhealthy.
set -euo pipefail

sudo mkdir -p /etc/systemd/system/nginx.service.d
sudo tee /etc/systemd/system/nginx.service.d/restart.conf >/dev/null <<'UNIT'
[Service]
Restart=on-failure
RestartSec=5
UNIT

sudo tee /etc/systemd/system/praanfit-watchdog.service >/dev/null <<'UNIT'
[Unit]
Description=Restart the PraanFit backend if it is unhealthy
Requires=docker.service
After=docker.service

[Service]
Type=oneshot
ExecStart=/bin/sh -c 'docker ps -q --filter health=unhealthy --filter label=com.docker.compose.service=praanfit-backend | xargs -r docker restart'
UNIT

sudo tee /etc/systemd/system/praanfit-watchdog.timer >/dev/null <<'UNIT'
[Unit]
Description=Check the PraanFit backend every minute

[Timer]
OnBootSec=5min
OnUnitActiveSec=1min

[Install]
WantedBy=timers.target
UNIT

sudo systemctl daemon-reload
sudo systemctl enable --now praanfit-watchdog.timer
