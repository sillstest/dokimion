#!/usr/bin/env python3
"""Turn `aws ecr describe-image-scan-findings` JSON into a markdown report.

Usage: ecr-scan-report.py <findings.json> <image-ref> [fail-on]
  fail-on: comma list of severities that fail the step (e.g. CRITICAL or CRITICAL,HIGH).
           Empty = report only. With enhanced scanning (Amazon Inspector) only findings that
           have a fix available count toward failing; basic scanning doesn't say, so all count.
Writes the report to $GITHUB_STEP_SUMMARY (stdout when unset). Exit 1 = fail-on matched.
"""
import json, os, sys, collections

ORDER = ["CRITICAL", "HIGH", "MEDIUM", "LOW", "INFORMATIONAL", "UNDEFINED"]
path, image = sys.argv[1], sys.argv[2]
fail_on = {s.strip().upper() for s in (sys.argv[3] if len(sys.argv) > 3 else "").split(",") if s.strip()}
doc = json.load(open(path))
f = doc.get("imageScanFindings") or {}

rows = []  # (severity, id, package, version, fixed_in, fix_available)
for x in f.get("findings") or []:  # basic scanning
    a = {k["key"]: k["value"] for k in x.get("attributes", [])}
    rows.append((x.get("severity", "UNDEFINED"), x.get("name", ""), a.get("package_name", ""),
                 a.get("package_version", ""), "", None))
for x in f.get("enhancedFindings") or []:  # enhanced scanning (Inspector)
    d = x.get("packageVulnerabilityDetails") or {}
    pk = (d.get("vulnerablePackages") or [{}])[0]
    rows.append((x.get("severity", "UNDEFINED"), d.get("vulnerabilityId", x.get("title", "")),
                 pk.get("name", ""), pk.get("version", ""), pk.get("fixedInVersion", "") or "",
                 x.get("fixAvailable") == "YES"))
enhanced = bool(f.get("enhancedFindings"))

counts = collections.Counter(r[0] for r in rows) or collections.Counter(f.get("findingSeverityCounts") or {})
out = open(os.environ.get("GITHUB_STEP_SUMMARY") or "/dev/stdout", "a")
w = lambda s="": print(s, file=out)

status = (doc.get("imageScanStatus") or {}).get("status", "?")
w(f"## Registry scan: `{image}`")
w()
w(f"Scan status: **{status}** · scanning type: **{'enhanced (Inspector)' if enhanced else 'basic'}**")
w()
w("| " + " | ".join(s.title() for s in ORDER[:4]) + " |")
w("|" + "---|" * 4)
w("| " + " | ".join(str(counts.get(s, 0)) for s in ORDER[:4]) + " |")

top = sorted((r for r in rows if r[0] in ("CRITICAL", "HIGH")), key=lambda r: (ORDER.index(r[0]), r[2], r[1]))
if top:
    by_pkg = collections.OrderedDict()
    for r in top:
        by_pkg.setdefault((r[2], r[3]), []).append(r)
    w()
    w(f"<details><summary>{len(top)} critical/high finding(s) in {len(by_pkg)} package(s)</summary>")
    w()
    w("| Package | Version | Worst | Findings" + (" | Fixed in" if enhanced else "") + " |")
    w("|---|---|---|---|" + ("---|" if enhanced else ""))
    for (p, v), rs in by_pkg.items():
        ids = ", ".join(sorted({r[1] for r in rs}))
        fx = ", ".join(sorted({r[4] for r in rs if r[4]}))
        w(f"| {p} | {v} | {rs[0][0]} | {ids}" + (f" | {fx}" if enhanced else "") + " |")
    w()
    w("</details>")

failing = [r for r in rows if r[0] in fail_on and (r[5] is not False)]
if fail_on and not rows:  # counts only (no per-finding list): fall back to the counts
    failing = [s for s in fail_on if counts.get(s, 0)]
w()
if failing:
    w(f"❌ **Failing:** {len(failing)} finding(s) at {', '.join(sorted(fail_on))}"
      + (" with a fix available" if enhanced else "") + ".")
    sys.exit(1)
w("Report only (no fail-on threshold set)." if not fail_on else f"✅ No {', '.join(sorted(fail_on))} findings.")
