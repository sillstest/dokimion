#!/usr/bin/env bash
#
# test.sh — run the Dokimion tests the Docker image build skips (-DskipTests).
# Stands up two throwaway MongoDB containers on the ports the tests expect, runs `mvn test`
# over the reactor (minus the ui module) INSIDE a Maven container (root, host network) so it
# works regardless of host JDK/Maven and the repo's root-owned target/ dirs, then tears the
# Mongos down. Exit code = Maven's, so this is a clean "tests pass -> then build/push" gate.
#
#   deploy/test.sh            # run all non-ui module tests (beans, dal, services, ...)
#   deploy/test.sh dal        # run a single module's tests (e.g. dal, services, beans)
#
# dal tests -> localhost:37027, services tests -> localhost:37017 (src/test/resources).
set -euo pipefail
cd "$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"   # repo root
ROOT="$PWD"

MONGO_IMAGE_TEST="${MONGO_IMAGE_TEST:-mongo:7}"
MAVEN_IMAGE="${MAVEN_IMAGE:-maven:3.9-eclipse-temurin-21}"
M2_VOLUME="${M2_VOLUME:-dokimion-m2}"   # cached ~/.m2 across runs
DAL_PORT=37027; SVC_PORT=37017
DAL_C=dk-test-mongo-dal; SVC_C=dk-test-mongo-svc

dk() { if docker info >/dev/null 2>&1; then docker "$@"; else sg docker -c "$(printf '%q ' docker "$@")"; fi; }
cleanup() { echo "==> stopping test Mongo containers" >&2; dk rm -f "$DAL_C" "$SVC_C" >/dev/null 2>&1 || true; }
trap cleanup EXIT

dk version >/dev/null 2>&1 || { echo "ERROR: can't reach docker (open a new shell or 'newgrp docker')." >&2; exit 1; }

echo "==> starting throwaway Mongo: $DAL_C :$DAL_PORT, $SVC_C :$SVC_PORT (image $MONGO_IMAGE_TEST)" >&2
dk rm -f "$DAL_C" "$SVC_C" >/dev/null 2>&1 || true
dk run -d --rm --name "$DAL_C" -p "${DAL_PORT}:27017" "$MONGO_IMAGE_TEST" --bind_ip_all >/dev/null
dk run -d --rm --name "$SVC_C" -p "${SVC_PORT}:27017" "$MONGO_IMAGE_TEST" --bind_ip_all >/dev/null
for c in "$DAL_C" "$SVC_C"; do
  for i in $(seq 1 30); do
    dk exec "$c" mongosh --quiet --eval 'db.adminCommand({ping:1})' >/dev/null 2>&1 && break
    [ "$i" = 30 ] && { echo "ERROR: $c did not become ready." >&2; exit 1; }
    sleep 1
  done
done
echo "==> Mongo ready; running tests in $MAVEN_IMAGE (host network)" >&2

# -pl '!ui' matches the image build's module scope; add the requested module (with -am) if given.
if [ -n "${1:-}" ]; then MVN_ARGS=(-pl "$1" -am test); else MVN_ARGS=(-pl '!ui' test); fi

dk run --rm --network host \
  -v "$ROOT":/src -w /src \
  -v "$M2_VOLUME":/root/.m2 \
  "$MAVEN_IMAGE" \
  mvn -B "${MVN_ARGS[@]}"
rc=$?
echo "==> tests exit code: $rc (0 = all passed)" >&2
exit $rc
