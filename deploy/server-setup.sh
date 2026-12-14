#!/usr/bin/env bash
# One-time server setup for PraanFit on a VPS that already runs freememory.
# Run as the deploy user (with sudo access).
set -euo pipefail

echo "=== PraanFit Server Setup ==="

# 1. Install Docker if missing
if ! command -v docker &>/dev/null; then
  echo "Installing Docker..."
  curl -fsSL https://get.docker.com | sudo sh
  sudo usermod -aG docker "$USER"
  echo "Docker installed. You may need to log out and back in for group membership."
else
  echo "Docker already installed: $(docker --version)"
fi

# 2. Install Docker Compose plugin if missing
if ! docker compose version &>/dev/null; then
  echo "Installing Docker Compose plugin..."
  sudo apt-get update && sudo apt-get install -y docker-compose-plugin
else
  echo "Docker Compose already installed: $(docker compose version)"
fi

# 3. Create web root for the static site
sudo mkdir -p /var/www/praanfit
sudo chown "$USER:$USER" /var/www/praanfit
echo "Created /var/www/praanfit"

# 4. Create deploy directory for Docker Compose
DEPLOY_DIR="/opt/praanfit"
sudo mkdir -p "$DEPLOY_DIR"
sudo chown "$USER:$USER" "$DEPLOY_DIR"
echo "Created $DEPLOY_DIR"

# 5. Set up .env from example if not present
if [ ! -f "$DEPLOY_DIR/deploy/.env" ]; then
  mkdir -p "$DEPLOY_DIR/deploy"
  cat > "$DEPLOY_DIR/deploy/.env" <<'ENVEOF'
# Fill in these values before starting the backend.
POSTGRES_USER=praanfit
POSTGRES_PASSWORD=CHANGE_ME

YOUTUBE_API_KEY=
YOUTUBE_CHANNEL_ID=
YOUTUBE_PLAYLIST_IDS=
ENVEOF
  echo "Created $DEPLOY_DIR/deploy/.env — edit it with real values before deploying."
else
  echo "$DEPLOY_DIR/deploy/.env already exists, skipping."
fi

# 6. SSL certificates for praanfit.app
# Requires DNS A records pointing praanfit.app, www.praanfit.app, and api.praanfit.app
# to this server BEFORE running certbot.
echo ""
echo "=== SSL Setup ==="
echo "Make sure these DNS A records exist before proceeding:"
echo "  praanfit.app        → $(curl -sf https://checkip.amazonaws.com || echo '<your server IP>')"
echo "  www.praanfit.app    → same IP"
echo "  api.praanfit.app    → same IP"
echo ""
read -rp "DNS records ready? (y/n) " dns_ready
if [ "$dns_ready" = "y" ]; then
  sudo certbot certonly --nginx \
    -d praanfit.app \
    -d www.praanfit.app \
    -d api.praanfit.app
  echo "SSL certificates issued."
else
  echo "Skipping SSL. Run this later:"
  echo "  sudo certbot certonly --nginx -d praanfit.app -d www.praanfit.app -d api.praanfit.app"
fi

# 7. Deploy nginx config
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
NGINX_SRC="$SCRIPT_DIR/../praanfit-web-preview/nginx/praanfit.conf"
if [ -f "$NGINX_SRC" ]; then
  sudo cp "$NGINX_SRC" /etc/nginx/sites-enabled/praanfit
  sudo nginx -t && sudo systemctl reload nginx
  echo "nginx config deployed and reloaded."
else
  echo "nginx config not found at $NGINX_SRC — deploy it via GitHub Actions or manually."
fi

echo ""
echo "=== Setup Complete ==="
echo ""
echo "Next steps:"
echo "  1. Edit $DEPLOY_DIR/deploy/.env with real credentials"
echo "  2. Push code to GitHub — the workflows will deploy automatically"
echo "  3. Or deploy manually:"
echo "     cd $DEPLOY_DIR/deploy && docker compose up -d"
