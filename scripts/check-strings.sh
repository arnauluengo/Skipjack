#!/usr/bin/env bash
# Every string and plural in values/ must exist, with the same name and placeholders, in every
# translated values-*/. Run after touching any strings*.xml. Exits 1 and lists what is wrong.
set -euo pipefail
cd "$(dirname "$0")/../app/src/main/res"
exec python3 - <<'PY'
import glob, os, re, sys

# Brands and proper names stay as they are in every language.
BRANDS = {"app_name", "settings_sponsorblock", "captions_look_skipjack"}
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[a-zA-Z]")

def read(path):
    text = open(path, encoding="utf-8").read()
    out = {}
    for m in re.finditer(r'<(string|item)\s+name="([^"]+)"[^>]*>(.*?)</\1>', text, re.S):
        out.setdefault(m.group(2), set()).update(PLACEHOLDER.findall(m.group(3)))
    return out

base = {}
for f in glob.glob("values/strings*.xml"):
    base.update(read(f))
base = {k: v for k, v in base.items() if k not in BRANDS}

bad = 0
for d in sorted(glob.glob("values-*/")):
    if d.startswith(("values-night", "values-v")):
        continue
    have = {}
    for f in glob.glob(d + "strings*.xml"):
        have.update(read(f))
    for f in glob.glob(d + "strings*.xml") + glob.glob("values/strings*.xml"):
        for m in re.finditer(r'<(?:string|item)\s+name="([^"]+)"[^>]*>(.*?)</(?:string|item)>', open(f, encoding="utf-8").read(), re.S):
            if re.search(r"(?<!\\)'", m.group(2)) and not m.group(2).startswith("<!["):
                print(f"{f} {m.group(1)}: unescaped apostrophe (write \\')")
                bad = 1
    for name, marks in base.items():
        if name not in have:
            print(f"{d} missing {name}")
            bad = 1
        elif have[name] != marks:
            print(f"{d} {name}: placeholders {sorted(marks)} vs {sorted(have[name])}")
            bad = 1
print("strings: every language matches" if not bad else "strings: fix the above", file=sys.stderr)
sys.exit(1 if bad else 0)
PY
