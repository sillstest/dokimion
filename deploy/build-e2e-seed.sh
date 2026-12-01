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
// Projects the E2E suite opens: Dokimion, Dokimion_LS, and Paratext2 (TC29 "load more testcases"
// needs Paratext2's ~494 testcases). Collection prefixes are the lowercased/truncated project slugs.
const KEEP_SLUGS  = ['dokimion', 'dokimionls', 'paratext2'];
const KEEP_NAMES  = ['Dokimion', 'Dokimion_LS', 'Paratext2'];
const KEEP_USERS  = ['Tester', 'NormalTester'];
// fs.files/fs.chunks (GridFS attachments) are intentionally NOT kept: no kept testcase references
// an attachment, and they are ~14MB of orphaned blobs from other projects. The app recreates them
// on demand if a test uploads one.
const GLOBAL_KEEP = ['projects','users','RoleCapability','DefaultProjectAttributes','TestcaseSizes','sequencer'];

// 1) drop every per-project collection that isn't one of the kept projects, AND drop the audit
//    _Event/_Comment collections even for kept projects (the tests never read history — they're
//    the bulk of the size and add nothing).
db.getCollectionNames().forEach(c => {
  if (GLOBAL_KEEP.includes(c)) return;
  const slug = c.split('_')[0];
  if (!KEEP_SLUGS.includes(slug) || /_Event$|_Comment$/.test(c)) db[c].drop();
});
// 2) keep only the kept projects and the two test users
db.projects.deleteMany({ name: { $nin: KEEP_NAMES } });
db.users.deleteMany({ login: { $nin: KEEP_USERS } });

// 3) Paratext2 is kept ONLY so TC29 can test pagination (>50 test cases -> "Load more"); the test
//    never reads testcase content. Its 494 real test cases carry free-text PII (emails, contact
//    names) in steps/descriptions, so blank all free-text and give each a generic name. This keeps
//    the row COUNT (what TC29 needs) while removing the content wholesale.
db.paratext2_TestCase.find({}, { _id: 1 }).forEach(d => {
  db.paratext2_TestCase.updateOne({ _id: d._id }, { $set: {
    name: 'Paratext2 TC ' + d._id,   // unique, content-free
    description: '', preconditions: '', results: '', steps: [], metaData: {}
  }});
});
// Paratext2 launches/suites embed full testcase content (steps, contact names); TC29 never uses
// them, so drop them outright (Dokimion_LS's launches/suites ARE kept — its launch tests need them).
['paratext2_Launch', 'paratext2_TestSuite'].forEach(c => { if (db.getCollectionNames().includes(c)) db[c].drop(); });

// 4) Anonymize EVERY email anywhere in EVERY document — structured fields AND any free-text —
//    remapping each distinct address consistently (so by-email project access still resolves).
//    Operate on the EJSON string (robust against BSON types: emails are plain JSON string values
//    and never appear inside type markers like {"$oid":...}).
const emailRe = /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g;
const map = {}; let ctr = 0;
const anonStr = s => s.replace(emailRe, m => (map[m] || (map[m] = 'seeduser' + (++ctr) + '@example.com')));
db.getCollectionNames().forEach(c => {
  db[c].find({}).forEach(doc => {
    const s = EJSON.stringify(doc);
    const s2 = anonStr(s);
    if (s2 !== s) db[c].replaceOne({ _id: doc._id }, EJSON.parse(s2));
  });
});
print('pruned to projects=' + db.projects.countDocuments() + ' users=' + db.users.countDocuments() + '; anonymized ' + Object.keys(map).length + ' distinct emails');

// 5) safety assertion: no real address (…@…sil.org) may remain ANYWHERE in ANY document
let leaks = 0;
db.getCollectionNames().forEach(c => {
  db[c].find({}).forEach(doc => { if (/[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]*sil\.org/i.test(JSON.stringify(doc))) leaks++; });
});
if (leaks > 0) { print('LEAK: ' + leaks + ' docs still contain a *@sil.org address'); quit(1); }
print('leak check: clean (deep scan of all fields)');
JS

echo "==> dumping sanitized seed -> $OUT" >&2
mkdir -p "$(dirname "$OUT")"
dk exec "$SCRATCH" mongodump --db "$DB" --archive --gzip > "$OUT"
echo "==> wrote $(du -h "$OUT" | cut -f1). Review it, then commit as the E2E fixture." >&2
