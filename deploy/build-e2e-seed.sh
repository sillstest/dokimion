#!/usr/bin/env bash
#
# build-e2e-seed.sh — produce the SANITIZED, minimal MongoDB seed the Selenium E2E suite restores.
# Dumps the live dk-mongo (read-only), restores it into a throwaway Mongo, then:
#   * prunes to only the projects/users the tests need (Dokimion, Dokimion_LS; Tester, NormalTester)
#   * drops every other project's collections and all other users (removes their PII wholesale)
#   * consistently anonymizes every remaining email (so by-email project access still resolves)
# ...and dumps the result to Dokimion_Tests/fixtures/seed.archive.gz. dk-mongo is NOT modified.
#
#   deploy/build-e2e-seed.sh
#
# Keeps test-user password HASHES intact (so Tester1!!!/NormalTester1! still log in). Scrubs email
# fields only; free-text content (test steps/descriptions) is assumed to be about software testing,
# not third-party PII — review the output if that assumption doesn't hold for your data.
set -euo pipefail
cd "$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

DB="${DB:-dokimion}"
SRC_CONTAINER="${SRC_CONTAINER:-dk-mongo}"
SCRATCH="e2e-seed-build"
OUT="${1:-Dokimion_Tests/fixtures/seed.archive.gz}"

dk() { if docker info >/dev/null 2>&1; then docker "$@"; else sg docker -c "$(printf '%q ' docker "$@")"; fi; }
cleanup() { dk rm -f "$SCRATCH" >/dev/null 2>&1 || true; }
trap cleanup EXIT

dk version >/dev/null 2>&1 || { echo "ERROR: can't reach docker." >&2; exit 1; }
dk inspect "$SRC_CONTAINER" >/dev/null 2>&1 || { echo "ERROR: source container '$SRC_CONTAINER' not running." >&2; exit 1; }

echo "==> starting throwaway Mongo ($SCRATCH)" >&2
dk rm -f "$SCRATCH" >/dev/null 2>&1 || true
dk run -d --rm --name "$SCRATCH" mongo:7 --bind_ip_all >/dev/null
for i in $(seq 1 30); do dk exec "$SCRATCH" mongosh --quiet --eval 'db.adminCommand({ping:1})' >/dev/null 2>&1 && break; sleep 1; [ "$i" = 30 ] && { echo "scratch mongo not ready" >&2; exit 1; }; done

echo "==> copying live data (read-only dump of $SRC_CONTAINER) into the scratch Mongo" >&2
dk exec "$SRC_CONTAINER" mongodump --db "$DB" --archive --gzip \
  | dk exec -i "$SCRATCH" mongorestore --archive --gzip --drop --nsInclude "$DB.*"

echo "==> pruning + anonymizing" >&2
dk exec -i "$SCRATCH" mongosh "$DB" --quiet <<'JS'
const KEEP_SLUGS  = ['dokimion', 'dokimionls'];               // Dokimion, Dokimion_LS collection prefixes
const KEEP_NAMES  = ['Dokimion', 'Dokimion_LS'];
const KEEP_USERS  = ['Tester', 'NormalTester'];
// fs.files/fs.chunks (GridFS attachments) are intentionally NOT kept: no kept testcase references
// an attachment, and they are ~14MB of orphaned blobs from other projects. The app recreates them
// on demand if a test uploads one.
const GLOBAL_KEEP = ['projects','users','RoleCapability','DefaultProjectAttributes','TestcaseSizes','sequencer'];
const EMAIL_FIELDS = ['email','createdBy','lastModifiedBy','author'];

// 1) drop every per-project collection that isn't one of the kept projects, AND drop the audit
//    _Event/_Comment collections even for kept projects (the tests never read history — they're
//    the bulk of the size and add nothing).
db.getCollectionNames().forEach(c => {
  if (GLOBAL_KEEP.includes(c)) return;
  const slug = c.split('_')[0];
  if (!KEEP_SLUGS.includes(slug) || /_Event$|_Comment$/.test(c)) db[c].drop();
});
// 2) keep only the two projects and the two test users
db.projects.deleteMany({ name: { $nin: KEEP_NAMES } });
db.users.deleteMany({ login: { $nin: KEEP_USERS } });

// 3) collect every remaining email string, then remap each consistently everywhere
const emails = new Set();
db.getCollectionNames().forEach(c => {
  EMAIL_FIELDS.forEach(f => db[c].distinct(f).forEach(v => { if (typeof v === 'string' && v.includes('@')) emails.add(v); }));
  db[c].distinct('readWriteUsers').forEach(v => { if (typeof v === 'string' && v.includes('@')) emails.add(v); });
});
let i = 0;
emails.forEach(real => {
  const anon = 'seeduser' + (++i) + '@example.com';
  db.getCollectionNames().forEach(c => {
    EMAIL_FIELDS.forEach(f => db[c].updateMany({ [f]: real }, { $set: { [f]: anon } }));
    db[c].updateMany({ readWriteUsers: real }, { $set: { 'readWriteUsers.$[e]': anon } }, { arrayFilters: [{ 'e': real }] });
  });
});
print('pruned to projects=' + db.projects.countDocuments() + ' users=' + db.users.countDocuments() + '; anonymized ' + emails.size + ' distinct emails');

// 4) safety assertion: no '@sil.org' (or any real-looking email) must remain
let leaks = 0;
db.getCollectionNames().forEach(c => {
  EMAIL_FIELDS.forEach(f => { leaks += db[c].countDocuments({ [f]: /@sil\.org/i }); });
  leaks += db[c].countDocuments({ readWriteUsers: /@sil\.org/i });
});
if (leaks > 0) { print('LEAK: ' + leaks + ' docs still contain @sil.org'); quit(1); }
print('leak check: clean');
JS

echo "==> dumping sanitized seed -> $OUT" >&2
mkdir -p "$(dirname "$OUT")"
dk exec "$SCRATCH" mongodump --db "$DB" --archive --gzip > "$OUT"
echo "==> wrote $(du -h "$OUT" | cut -f1). Review it, then commit as the E2E fixture." >&2
