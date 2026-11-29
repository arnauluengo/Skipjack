#!/usr/bin/env bash
# What people ask for, straight from the issue trackers of the YouTube clients people use.
# Appends new finds to docs/backlog-research.md (never rewrites what's there, so runs accumulate).
# Reddit blocks this machine (403), GitHub's API does not; re-run by the scheduler, ~every 3 h.
set -euo pipefail
cd "$(dirname "$0")/.."
out="docs/backlog-research.md"
stamp="$(date -u +%Y-%m-%dT%H:%MZ)"
[ -f "$out" ] || printf '# What people ask for (research log)\n\nOpen issues ranked by reactions, from the clients people use instead of the YouTube app.\n' > "$out"

repos=(
  TeamNewPipe/NewPipe
  ReVanced/revanced-patches
  yuliskov/SmartTube
  libre-tube/LibreTube
  TeamNewPipe/NewPipeExtractor
)

python3 - "$out" "$stamp" "${repos[@]}" <<'PY'
import json, os, sys, urllib.request

out, stamp, repos = sys.argv[1], sys.argv[2], sys.argv[3:]
seen = set()
if os.path.exists(out):
    with open(out, encoding="utf-8") as f:
        for line in f:
            if line.startswith("- ["):
                seen.add(line.split("](")[1].split(")")[0] if "](" in line else line)

added = []
for repo in repos:
    url = (f"https://api.github.com/repos/{repo}/issues"
           "?state=open&sort=reactions&direction=desc&per_page=25")
    req = urllib.request.Request(url, headers={
        "Accept": "application/vnd.github+json",
        "User-Agent": "MyTube-backlog/1.0",
    })
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            items = json.load(r)
    except Exception as e:  # rate limit / offline: the next run catches up
        added.append(f"\n<!-- {repo}: {e} -->")
        continue
    for it in items:
        if "pull_request" in it:
            continue
        score = (it.get("reactions") or {}).get("total_count", 0) + it.get("comments", 0) // 3
        if score < 8:
            continue
        link = it["html_url"]
        if link in seen:
            continue
        seen.add(link)
        title = " ".join(it["title"].split())
        added.append(f"- [{title}]({link}) — {repo}, {score} pts")

with open(out, "a", encoding="utf-8") as f:
    if len(added) > 1:
        f.write(f"\n## {stamp}\n\n" + "\n".join(a for a in added if a.startswith("- [")) + "\n")
    else:
        f.write(f"\n<!-- {stamp}: nothing new -->\n")
print(f"{stamp}: {len([a for a in added if a.startswith('- [')])} new")
PY
