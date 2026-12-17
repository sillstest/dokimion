#!/bin/bash
# STAGING ONLY (s-dokimion3): turn on the plain-HTTP test listener at
#   http://s-dokimion3.psonet:8081/
# HTTPS is not touched: :443 (LB-only, mTLS) and the :80 -> https redirect keep working.
# Undo with http_test_disable.sh.
#
# Run from this directory:  sudo ./http_test_enable.sh [client-ip]
#   client-ip defaults to the address of the SSH session running this script
#   (falls back to the 10.255.255.58 already in http_test.conf).

set -euo pipefail

NGINX=/usr/local/nginx/nginx
NGINX_CONF=/etc/nginx/nginx.conf
AVAIL=/etc/nginx/sites-available/http_test.conf
ENABLED=/etc/nginx/sites-enabled/http_test.conf
SRC="$(cd "$(dirname "$0")" && pwd)/http_test.conf"
PORT=8081

[ "$(id -u)" -eq 0 ] || { echo "run with sudo" >&2; exit 1; }
[ "$(hostname -s)" = "s-dokimion3" ] || { echo "refusing: this is $(hostname -s), not s-dokimion3" >&2; exit 1; }
[ -f "$SRC" ] || { echo "missing $SRC" >&2; exit 1; }

# sudo resets SSH_CLIENT, so read the login's remote address from utmp instead.
CLIENT_IP="${1:-$(who -m 2>/dev/null | sed -nE 's/.*\(([0-9.]+)\).*/\1/p')}"

# 1. Install the server block; substitute the client IP if one was given.
install -m 644 -o root -g root "$SRC" "$AVAIL"
if [ -n "$CLIENT_IP" ]; then
    sed -i "s/^\(\s*allow \)10\.255\.255\.58;.*/\1$CLIENT_IP;   # added by http_test_enable.sh $(date +%F)/" "$AVAIL"
fi
ln -sfn ../sites-available/http_test.conf "$ENABLED"

# 2. Test the full config; back out on failure so nginx is never left broken.
if ! "$NGINX" -t -c "$NGINX_CONF"; then
    echo "nginx config test failed -- removing $ENABLED" >&2
    rm -f "$ENABLED"
    exit 1
fi

# 3. Reload (same as the unit's ExecReload).
systemctl reload nginx

# 4. Firewall, only if ufw is active.
if command -v ufw >/dev/null && ufw status | grep -q "Status: active"; then
    if [ -n "$CLIENT_IP" ]; then
        ufw allow from "$CLIENT_IP" to any port "$PORT" proto tcp comment 'dokimion http test'
    else
        echo "WARNING: ufw is active but no client IP known; port $PORT stays closed" >&2
    fi
fi

# 5. Check.
sleep 1
grep -E "^\s*allow" "$AVAIL"
curl -s -o /dev/null -w "local check http://127.0.0.1:$PORT/ -> %{http_code}\n" \
     -H "Host: s-dokimion3.psonet" "http://127.0.0.1:$PORT/" || true
echo "Enabled. Browse to http://s-dokimion3.psonet:$PORT/"
