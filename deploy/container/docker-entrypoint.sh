#!/usr/bin/env bash
#
# Renders /etc/dokimion/quack.properties from env, then starts nginx (:80) and Jetty 12 (dokimion-server.jar) +
# quack.war (:8080). Secrets arrive as env vars (on EKS: ConfigMap + Secret). Nothing sensitive
# is baked into the image.
#
# Mongo:  set MONGO_URI (plain connection string) — the preferred path; it bypasses the app's
#         AES-encrypted mongo.password logic. Example:
#           mongodb://mongo-0.mongo.dokimion.svc.cluster.local:27017/?replicaSet=rs0
# Admin:  AUTH_ADMIN_PASSWORD is a PBKDF2 hash of the admin password (pbkdf2-sha256:...), made with
#           java api/src/main/java/com/testquack/api/security/AdminPasswordHash.java 'YourAdminPassword'
#         Injecting plaintext makes admin login fail. (The legacy AES ciphertext still works but
#         logs a warning -- its key is public, so it is no better than plaintext.)
set -euo pipefail

# ---- structural / non-secret defaults (override via env) -------------------
: "${MONGO_URI:=}"                      # preferred; when set, replicaSet/username/password are ignored
: "${MONGO_REPLICASET:=}"              # fallback only (needs AES-encrypted MONGO_PASSWORD)
: "${MONGO_DBNAME:=dokimion}"
: "${MONGO_USERNAME:=}"                # empty => app adds no credentials
: "${MONGO_PASSWORD:=}"
# Single sign-on is switched on by AUTH_ALB_OIDC_SIGNER_ARN alone: with it set, the SSO provider is the
# default (it also does password logins, for the admin fallback); without it, plain password logins.
if [ -n "${AUTH_ALB_OIDC_SIGNER_ARN:-}" ]; then
  : "${WHORU_AUTH_PROVIDER:=com.testquack.api.security.AlbOidcAuthProvider}"
  if [ "${WHORU_AUTH_PROVIDER}" != "com.testquack.api.security.AlbOidcAuthProvider" ]; then
    echo "ERROR: AUTH_ALB_OIDC_SIGNER_ARN is set but WHORU_AUTH_PROVIDER=${WHORU_AUTH_PROVIDER}, which" >&2
    echo "       would silently ignore it. Unset WHORU_AUTH_PROVIDER, or unset the ARN to turn SSO off." >&2
    exit 1
  fi
fi
: "${WHORU_AUTH_PROVIDER:=com.testquack.api.security.DbAuthProvider}"
: "${WHORU_SESSION_PROVIDER:=ru.greatbit.whoru.auth.providers.HazelcastSessionProvider}"
: "${STUB_LOGIN:=somelogin}"
: "${AUTH_DOMAIN:=localhost}"
: "${AUTH_SESSION_TTL:=6000000}"
: "${AUTH_ADMIN_LOGIN:=admin}"
: "${AUTH_ADMIN_LOGINS:=}"
# Admin API token (Whoru-Api-Token header): unset or empty = a fresh random one at each start, which
# nobody knows, so the token is effectively off. Never left empty (an empty token used to make every
# login an admin) and never logged. A given value must be at least 32 characters.
if [ -z "${AUTH_ADMIN_TOKEN:-}" ]; then
  AUTH_ADMIN_TOKEN="$(od -An -tx1 -N32 /dev/urandom | tr -d ' \n')"
elif [ "${#AUTH_ADMIN_TOKEN}" -lt 32 ]; then
  echo "ERROR: AUTH_ADMIN_TOKEN is shorter than 32 characters; use a long random value or leave it unset." >&2
  exit 1
fi
: "${AUTH_ALB_OIDC_SIGNER_ARN:=}"      # ALB ARN for single sign-on (AlbOidcAuthProvider); empty = off
: "${AUTH_ALB_OIDC_CLIENT_ID:=}"       # OIDC client ID of Dokimion's ALB rule; required when the ARN is set
: "${AUTH_ALB_OIDC_CONTACT:=}"         # who SSO users without an account should ask (e.g. Bob)
: "${AUTH_ALB_OIDC_LOGOUT_URL:=}"      # SSO logout lands here (platform's Cognito logout URL, https)
: "${AUTH_ALB_OIDC_SESSION_COOKIE:=AWSALBAuthSessionCookie}"  # ALB rule's session cookie name
: "${ENTITY_LOCK_TTL_MIN:=5}"
: "${HAZELCAST_GROUP_NAME:=dokimion}"
: "${HAZELCAST_GROUP_PASSWORD:=dokimion}"
: "${HAZELCAST_TTL_SEC:=1209600}"
: "${HAZELCAST_PORT:=5903}"
: "${HAZELCAST_BACKUP_COUNT:=1}"
: "${HAZELCAST_TCPIP_ENABLED:=true}"
: "${STORAGE_PROVIDER:=com.testquack.storage.MongoStorage}"
: "${QUACK_TRACKER:=com.testquack.tracker.DummyTracker}"
: "${QUACK_API_ENDPOINT:=http://localhost/api}"   # self-reference via the in-pod nginx (NOT the public URL)
: "${QUACK_UI_URL:=http://localhost}"
: "${QUACK_MULTI_ORG_MODE:=false}"
: "${QUACK_ORGS_ENABLED:=false}"
: "${QUACK_ORG_SESSIONS_CAPACITY:=5}"

umask 077
mkdir -p /etc/dokimion
PROPS=/etc/dokimion/quack.properties

# This image generates its config from the baked template + env at startup. Mounting a pre-filled
# quack.properties is NOT supported: if one is mounted, refuse to start (don't silently use it, and
# don't overwrite the host's file). A file merely left over from an earlier start of this same
# container (`docker restart` / `docker start` keep the writable layer) is fine: it is re-rendered
# from the current env below, so its old contents are never used.
is_mountpoint() { awk -v p="$1" '$5 == p { found = 1 } END { exit !found }' /proc/self/mountinfo; }
if is_mountpoint "$PROPS"; then
  echo "ERROR: $PROPS already exists (a config file was mounted into the container)." >&2
  echo "       This image renders its config from /opt/dokimion/quack.properties.tmpl + env vars" >&2
  echo "       at startup; mounting a quack.properties is not supported. Remove the mount and pass" >&2
  echo "       config via environment variables instead." >&2
  exit 1
fi

# ---- required env ----
if [ -z "${MONGO_URI}" ] && [ -z "${MONGO_REPLICASET}" ]; then
  echo "ERROR: set MONGO_URI (preferred) or MONGO_REPLICASET" >&2; exit 1
fi
: "${AUTH_ADMIN_PASSWORD:?AUTH_ADMIN_PASSWORD is required (PBKDF2 hash — see AdminPasswordHash.java)}"

export MONGO_URI MONGO_REPLICASET MONGO_DBNAME MONGO_USERNAME MONGO_PASSWORD \
  WHORU_AUTH_PROVIDER WHORU_SESSION_PROVIDER STUB_LOGIN AUTH_DOMAIN AUTH_SESSION_TTL \
  AUTH_ADMIN_LOGIN AUTH_ADMIN_PASSWORD AUTH_ADMIN_LOGINS AUTH_ADMIN_TOKEN ENTITY_LOCK_TTL_MIN \
  HAZELCAST_GROUP_NAME HAZELCAST_GROUP_PASSWORD HAZELCAST_TTL_SEC HAZELCAST_PORT \
  HAZELCAST_BACKUP_COUNT HAZELCAST_TCPIP_ENABLED STORAGE_PROVIDER QUACK_TRACKER \
  QUACK_API_ENDPOINT QUACK_UI_URL QUACK_MULTI_ORG_MODE \
  QUACK_ORGS_ENABLED QUACK_ORG_SESSIONS_CAPACITY AUTH_ALB_OIDC_SIGNER_ARN AUTH_ALB_OIDC_CLIENT_ID \
  AUTH_ALB_OIDC_CONTACT AUTH_ALB_OIDC_LOGOUT_URL AUTH_ALB_OIDC_SESSION_COOKIE

envsubst < /opt/dokimion/quack.properties.tmpl > "$PROPS"
chmod 600 "$PROPS"
echo "[entrypoint] rendered $PROPS from env (mongo.uri set: $([ -n "$MONGO_URI" ] && echo yes || echo no), domain=${AUTH_DOMAIN})"

# Run nginx and the app side by side and supervise both from this shell: if EITHER exits, stop the
# other and exit, so the container dies and Kubernetes restarts it. (Only this shell can `wait` on
# them -- a watcher in a subshell cannot, and once the shell `exec`s java nobody reaps nginx.)
# tini (PID 1) delivers SIGTERM/SIGINT to this shell; the trap passes them on to both.
nginx -g 'daemon off;' &
NGINX_PID=$!
java \
  -Dspring.hazelcast.enable="${SPRING_HAZELCAST_ENABLE:-false}" \
  ${JAVA_OPTS:--Xms512m -Xmx2g -XX:+UseG1GC -XX:MaxMetaspaceSize=512m} \
  -Xbootclasspath/a:/etc/dokimion \
  -jar /opt/dokimion/lib/dokimion-server.jar \
  --port 8080 \
  /opt/dokimion/quack.war &
JAVA_PID=$!

stop_all() { kill -TERM "$JAVA_PID" "$NGINX_PID" 2>/dev/null || true; }
trap stop_all TERM INT

set +e
wait -n -p EXITED "$NGINX_PID" "$JAVA_PID"   # returns when one exits, or early on a trapped signal
rc=$?
case "${EXITED:-}" in
  "$NGINX_PID") echo "[entrypoint] nginx exited ($rc); stopping the app" >&2 ;;
  "$JAVA_PID")  echo "[entrypoint] app exited ($rc); stopping nginx" >&2 ;;
esac
stop_all
wait "$JAVA_PID" 2>/dev/null; java_rc=$?
[ "${EXITED:-}" = "$JAVA_PID" ] || rc=$java_rc   # report the app's status unless it already exited
wait "$NGINX_PID" 2>/dev/null
exit "$rc"
