#!/bin/bash
# STAGING ONLY (s-dokimion3): remove the plain-HTTP test listener on :8081 and return
# nginx to its normal HTTPS-only setup:
#   :80  -> 301 to https
#   :443 -> LB only (lb_access.h + lb_mtls.h)
# Reverses http_test_enable.sh. Safe to run more than once.
#
# Run:  sudo ./http_test_disable.sh

set -euo pipefail

NGINX=/usr/local/nginx/nginx
NGINX_CONF=/etc/nginx/nginx.conf
AVAIL=/etc/nginx/sites-available/http_test.conf
ENABLED=/etc/nginx/sites-enabled/http_test.conf
PORT=8081

[ "$(id -u)" -eq 0 ] || { echo "run with sudo" >&2; exit 1; }
[ "$(hostname -s)" = "s-dokimion3" ] || { echo "refusing: this is $(hostname -s), not s-dokimion3" >&2; exit 1; }

# 1. Disable and remove the server block.
rm -f "$ENABLED" "$AVAIL"

# 2. Test and reload.
"$NGINX" -t -c "$NGINX_CONF"
systemctl reload nginx

# 3. Remove the firewall rule(s) the enable script added, if ufw is active.
if command -v ufw >/dev/null && ufw status | grep -q "Status: active"; then
    # delete by number, highest first, so numbering stays valid
    for n in $(ufw status numbered | grep -E "\b$PORT/tcp\b.*dokimion http test" \
               | sed -E 's/^\[ *([0-9]+)\].*/\1/' | sort -rn); do
        yes | ufw delete "$n"
    done
fi

# 4. Check: 8081 closed, 80 redirects, 443 still asks for the LB client cert.
sleep 1
ss -ltn | grep -q ":$PORT " && echo "WARNING: something still listens on :$PORT" >&2 || echo ":$PORT closed"
curl -s -o /dev/null -w ":80  -> %{http_code} %{redirect_url}\n" http://127.0.0.1/ || true
curl -sk -o /dev/null -w ":443 -> %{http_code} (400 = client cert required, expected)\n" https://127.0.0.1/ || true
echo "Disabled. Normal access is https://s-dokimion.psonet/ via the load balancer."
