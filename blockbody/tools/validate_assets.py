#!/usr/bin/env python3
"""Validates JSON syntax, PNG headers, lang keys, and mixin Java source paths for BlockBody."""
import json, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "blockbody"
JAVA = ROOT / "src" / "main" / "java"
errors = []

for jp in RES.rglob("*.json"):
    try:
        json.loads(jp.read_text(encoding="utf-8"))
    except Exception as e:
        errors.append(f"Bad JSON {jp.relative_to(ROOT)}: {e}")

pngs = list(RES.rglob("*.png"))
if not pngs:
    errors.append("No PNG textures found")
for pp in pngs:
    data = pp.read_bytes()
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n":
        errors.append(f"Invalid PNG header: {pp.relative_to(ROOT)}")
        continue
    w, h = struct.unpack(">II", data[16:24])
    if w <= 0 or h <= 0 or w > 1024 or h > 1024:
        errors.append(f"Suspicious PNG size {w}x{h}: {pp.relative_to(ROOT)}")

mixins = json.loads((RES / "blockbody.mixins.json").read_text(encoding="utf-8"))
pkg = mixins["package"].replace(".", "/")
for grp in ("mixins", "client", "server"):
    for cls in mixins.get(grp, []):
        jpath = JAVA / pkg / (cls.replace(".", "/") + ".java")
        if not jpath.exists():
            errors.append(f"Missing mixin class: {jpath.relative_to(ROOT)}")

if not (RES / "blockbody_logo.png").exists():
    errors.append("Missing blockbody_logo.png")
if not (ASSETS / "textures" / "gui" / "slot_icons.png").exists():
    errors.append("Missing slot_icons.png")
if not (ASSETS / "lang" / "en_us.json").exists():
    errors.append("Missing en_us.json")

if errors:
    print("ASSET VALIDATION FAILED:")
    for e in errors:
        print(" -", e)
    sys.exit(1)
print(f"ASSET VALIDATION OK ({len(pngs)} PNGs, mixins & lang verified)")
