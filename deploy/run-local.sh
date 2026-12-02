#!/usr/bin/env bash
#
# Local smoke-run of the Dokimion image + a Mongo container. This is the DEV/verify path only —
# NOT the EKS deployment (no ALB / Cognito / TLS; plain HTTP on :PORT). Mongo data PERSISTS in a
# named Docker volume ($MONGO_VOLUME, default dokimion-mongo-data) across up/rebuild/down.
#
#   deploy/run-local.sh up        # (re)create mongo + app (Mongo data persists in the volume)
#   deploy/run-local.sh restart   # restart the existing containers (keeps db)
#   deploy/run-local.sh rebuild   # docker build the image, then `up`
#   deploy/run-local.sh down      # remove containers + network (KEEPS the Mongo volume)
#   deploy/run-local.sh wipe      # remove containers + network + Mongo volume (FRESH db)
#   deploy/run-local.sh logs      # follow the app log
#   deploy/run-local.sh status    # ps + quick health (default)
#
# App config is the template BAKED INTO THE IMAGE (/opt/dokimion/quack.properties.tmpl), filled in
# at container startup by the entrypoint (envsubst) from the env vars passed below — NO host file
# is used at runtime and NO secrets are baked into the image.
# Overridable via env: IMAGE, MONGO_IMAGE, PORT, DOKIMION_HOST, ADMIN_PLAINTEXT, MONGO_VOLUME
#
# ---------------------------------------------------------------------------
# STARTUP OPTIONS (bringing the stack back up after a stop or `down`)
#
#   Restart stopped containers, Mongo data PRESERVED:
#       deploy/run-local.sh restart          # or:  docker start dk-mongo dk-app
#
#   Recreate the containers (Mongo data PRESERVED in its volume across up/rebuild/down):
#       deploy/run-local.sh up
#
#   Start completely fresh (delete the Mongo volume too):
#       deploy/run-local.sh wipe && deploy/run-local.sh up
#
#   Rebuild the image first (after code changes), then recreate:
#       deploy/run-local.sh rebuild
#
#   Browse by IP or over an `ssh -L 8088:localhost:8088` tunnel — set the host so
#   the session cookie matches how you reach it:
#       DOKIMION_HOST=localhost deploy/run-local.sh up
#
#   Open it:   http://<DOKIMION_HOST>:<PORT>/     login:  admin / <ADMIN_PLAINTEXT>
#              (defaults: http://s-dokimion3.psonet:8088   admin / DockerTest1)
#
#   Remove containers + network entirely when done:
#       deploy/run-local.sh down
# ---------------------------------------------------------------------------
set -euo pipefail

IMAGE="${IMAGE:-dokimion:verify}"
MONGO_IMAGE="${MONGO_IMAGE:-mongo:7}"   # stock image; mongod.conf is bind-mounted (see start_mongo)
PORT="${PORT:-8088}"
HOST_FQDN="${DOKIMION_HOST:-s-dokimion3.psonet}"   # must match how you browse (session cookie domain)
ADMIN_PLAINTEXT="${ADMIN_PLAINTEXT:-DockerTest1}"  # admin password; its PBKDF2 hash is computed below
NET=dk-net; MONGO=dk-mongo; APP=dk-app; VOL="${MONGO_VOLUME:-dokimion-mongo-data}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# Re-exec under the docker group if the socket isn't reachable (new group needs a fresh shell).
if ! docker info >/dev/null 2>&1; then
  if command -v sg >/dev/null && getent group docker | grep -qw "$(id -un)"; then
    exec sg docker -c "$(printf '%q ' "$0" "$@")"
  fi
  echo "ERROR: can't reach the docker daemon. Open a new shell or run: newgrp docker" >&2
  exit 1
fi

admin_hash() { java "$ROOT/api/src/main/java/com/testquack/api/security/AdminPasswordHash.java" "$ADMIN_PLAINTEXT"; }

# Stock mongo:7, configured by bind-mounting deploy/mongod.conf (the single source of truth, also
# fed to the k8s ConfigMap) read-only at /etc/mongod.conf and running `mongod --config`. The stock
# image's entrypoint prepends `mongod` when the first arg is a flag, so `--config …` runs mongod.
# /data/configdb is an inherited VOLUME from the mongo image (config-server dir, unused for a
# standalone mongod). Back it with a tmpfs so Docker creates no throwaway anonymous host volume.
start_mongo() {
  docker run -d --name "$MONGO" --network "$NET" \
    -v "${VOL}:/data/db" \
    -v "$ROOT/deploy/mongod.conf:/etc/mongod.conf:ro" \
    --tmpfs /data/configdb \
    "$MONGO_IMAGE" --config /etc/mongod.conf >/dev/null
}
# The entrypoint renders /etc/dokimion/quack.properties from the baked template using these env
# vars at startup. No host config file is mounted; no secrets are baked into the image.
start_app() {
  docker run -d --name "$APP" --network "$NET" -p "${PORT}:80" \
    -e MONGO_URI="mongodb://${MONGO}:27017/" -e MONGO_DBNAME=dokimion \
    -e AUTH_DOMAIN="$HOST_FQDN" -e QUACK_UI_URL="http://${HOST_FQDN}:${PORT}" \
    -e AUTH_ADMIN_PASSWORD="$(admin_hash)" \
    "$IMAGE" >/dev/null
}

case "${1:-status}" in
  up)
    docker rm -f "$APP" "$MONGO" >/dev/null 2>&1 || true
    docker network rm "$NET" >/dev/null 2>&1 || true
    docker network create "$NET" >/dev/null
    start_mongo; start_app
    echo "started.  URL: http://${HOST_FQDN}:${PORT}   login: admin / ${ADMIN_PLAINTEXT}"
    echo "(jetty ready in ~15-20s — check with: $0 status)"
    ;;
  restart)
    docker restart "$MONGO" "$APP" >/dev/null
    echo "restarted (db preserved).  URL: http://${HOST_FQDN}:${PORT}"
    ;;
  rebuild)
    # Only the app image is built; mongo is the stock image (mongod.conf is bind-mounted, not baked).
    DOCKER_BUILDKIT=1 docker build -f "$ROOT/deploy/Dockerfile" -t "$IMAGE" "$ROOT"
    exec "$0" up
    ;;
  down)
    docker rm -f "$APP" "$MONGO" >/dev/null 2>&1 || true
    docker network rm "$NET" >/dev/null 2>&1 || true
    echo "removed containers + network.  Mongo volume '$VOL' KEPT (data survives) — use 'wipe' to delete it."
    ;;
  wipe)
    docker rm -f "$APP" "$MONGO" >/dev/null 2>&1 || true
    docker network rm "$NET" >/dev/null 2>&1 || true
    docker volume rm "$VOL" >/dev/null 2>&1 || true
    echo "removed containers + network + Mongo volume '$VOL' — next 'up' starts a FRESH db."
    ;;
  logs) exec docker logs -f "$APP" ;;
  status)
    docker ps --filter "name=dk-" --format "  {{.Names}}  {{.Status}}  {{.Ports}}" || true
    curl -s -o /dev/null -w "  http://localhost:${PORT}/              -> %{http_code}\n" "http://localhost:${PORT}/" || true
    curl -s -o /dev/null -w "  http://localhost:${PORT}/api/user/session -> %{http_code} (401=up)\n" "http://localhost:${PORT}/api/user/session" || true
    ;;
  *) echo "usage: $0 {up|restart|rebuild|down|wipe|logs|status}" >&2; exit 2 ;;
esac
