#!/usr/bin/env bash
#
# B3 rebuild check (security_hardening_production.md): does the DEPLOYED image need a rebuild because
# its base image or OS packages have security fixes it doesn't have? Exit 0 = no, 1 = rebuild needed,
# 2 = the check itself could not run.
#
#   IMAGE      image to examine, already pulled (e.g. <ecr>/dokimion:v1.22.0)
#   PUSHED_AT  when IMAGE was pushed (ISO-8601), i.e. roughly when it was built
#   BASE       the runtime base image ref from deploy/Dockerfile (e.g. eclipse-temurin:21-jre-jammy)
#   SCAN_JSON  optional: output of `aws ecr describe-image-scan-findings` for IMAGE
#
# Signals (any one => rebuild needed):
#   1. base moved    - BASE was rebuilt after IMAGE was pushed
#   2. updates       - apt has *-security updates pending inside IMAGE
#   3. scan fixable  - registry scan has HIGH/CRITICAL findings with a fix available (enhanced
#                      scanning only; basic-scan counts are reported but don't trigger on their own)
#
# Writes a markdown report to $GITHUB_STEP_SUMMARY (or stdout when unset).
set -uo pipefail
: "${IMAGE:?}" "${PUSHED_AT:?}" "${BASE:?}"
command -v jq >/dev/null || { echo "::error::jq is required"; exit 2; }
OUT="${GITHUB_STEP_SUMMARY:-/dev/stdout}"
need=0

say() { printf '%s\n' "$*" >> "$OUT"; }
epoch() { date -u -d "$1" +%s; }

say "## Rebuild check: \`$IMAGE\`"
say ""
say "Image pushed: \`$PUSHED_AT\` · Base: \`$BASE\`"
say ""

# ---- 1. base moved --------------------------------------------------------------------------
if ! docker pull -q "$BASE" >/dev/null; then
  echo "::error::could not pull base image $BASE"; exit 2
fi
base_created=$(docker image inspect -f '{{.Created}}' "$BASE")
if [ "$(epoch "$base_created")" -gt "$(epoch "$PUSHED_AT")" ]; then
  say "- 🔴 **Base moved:** \`$BASE\` was rebuilt at \`$base_created\`, after this image was pushed."
  need=1
else
  say "- ✅ Base unchanged since the push (base built \`$base_created\`)."
fi

# ---- 2. pending security updates inside the image ------------------------------------------
if ! pending=$(docker run --rm --user 0 --entrypoint bash "$IMAGE" -c \
      'apt-get update -qq >/dev/null 2>&1 || exit 3; apt list --upgradable 2>/dev/null | grep -- "-security" || true'); then
  echo "::error::could not run apt inside $IMAGE"; exit 2
fi
n=$(printf '%s' "$pending" | grep -c . || true)
if [ "$n" -gt 0 ]; then
  say "- 🔴 **$n package(s) have security updates pending in the image:**"
  say ""
  say '```'
  say "$pending"
  say '```'
  need=1
else
  say "- ✅ No security updates pending inside the image."
fi

# ---- 3. registry scan -----------------------------------------------------------------------
if [ -n "${SCAN_JSON:-}" ] && [ -s "$SCAN_JSON" ]; then
  if jq -e '.imageScanFindings.enhancedFindings' "$SCAN_JSON" >/dev/null 2>&1; then
    fixable=$(jq '[.imageScanFindings.enhancedFindings[]
                   | select(.severity=="HIGH" or .severity=="CRITICAL")
                   | select(.fixAvailable=="YES")] | length' "$SCAN_JSON")
    if [ "$fixable" -gt 0 ]; then
      say "- 🔴 **Registry scan: $fixable HIGH/CRITICAL finding(s) with a fix available.**"
      need=1
    else
      say "- ✅ Registry scan: no HIGH/CRITICAL findings with a fix available."
    fi
  else
    counts=$(jq -r '.imageScanFindings.findingSeverityCounts // {} | to_entries
                    | map("\(.key)=\(.value)") | join(", ")' "$SCAN_JSON")
    say "- ℹ️ Registry scan (basic; fix availability not reported): ${counts:-no findings}."
  fi
else
  say "- ⚠️ Registry scan results unavailable (no scan, or no permission to read it)."
fi

say ""
if [ "$need" -eq 1 ]; then
  say "**Rebuild needed.** Push a commit to \`main\` so CI builds a new \`sha-*\` image (tags are"
  say "immutable, so an unchanged commit is skipped), then release it with the Release workflow."
  echo "::error::Rebuild needed: see the job summary."
  exit 1
fi
say "**No rebuild needed.**"
