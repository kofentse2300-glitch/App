#!/usr/bin/env python3
"""Validates JSON syntax, PNG headers, OGG Vorbis headers, sounds.json, particle refs,
lang keys, and mixin Java source paths for Toon Physics."""
import json, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "toonphysics"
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

sounds = json.loads((ASSETS / "sounds.json").read_text(encoding="utf-8"))
lang = json.loads((ASSETS / "lang" / "en_us.json").read_text(encoding="utf-8"))
for key, entry in sounds.items():
    sub = entry.get("subtitle")
    if sub and sub not in lang:
        errors.append(f"Missing subtitle lang key: {sub}")
    for s in entry.get("sounds", []):
        name = s.split(":", 1)[1]
        ogg = ASSETS / "sounds" / f"{name}.ogg"
        if not ogg.exists():
            errors.append(f"Missing sound file: {ogg.relative_to(ROOT)}")
        elif ogg.read_bytes()[:4] != b"OggS":
            errors.append(f"Invalid OGG header: {ogg.relative_to(ROOT)}")

for pf in (ASSETS / "particles").glob("*.json"):
    pdata = json.loads(pf.read_text(encoding="utf-8"))
    for tex in pdata.get("textures", []):
        name = tex.split(":", 1)[1]
        img = ASSETS / "textures" / "particle" / f"{name}.png"
        if not img.exists():
            errors.append(f"Missing particle texture {img.relative_to(ROOT)} referenced by {pf.name}")

for mf in (ASSETS / "models").rglob("*.json"):
    mdata = json.loads(mf.read_text(encoding="utf-8"))
    for _, tval in mdata.get("textures", {}).items():
        if tval.startswith("toonphysics:"):
            rel = tval.split(":", 1)[1]
            img = ASSETS / "textures" / f"{rel}.png"
            if not img.exists():
                errors.append(f"Missing model texture {img.relative_to(ROOT)} in {mf.name}")

mixins = json.loads((RES / "toonphysics.mixins.json").read_text(encoding="utf-8"))
pkg = mixins["package"].replace(".", "/")
for grp in ("mixins", "client", "server"):
    for cls in mixins.get(grp, []):
        jpath = JAVA / pkg / (cls.replace(".", "/") + ".java")
        if not jpath.exists():
            errors.append(f"Missing mixin class: {jpath.relative_to(ROOT)}")

for fx_name in ("bonk", "pow", "wham", "boing", "splat", "zip", "clang", "boom", "yikes"):
    fx_img = ASSETS / "textures" / "fx" / f"{fx_name}.png"
    if not fx_img.exists():
        errors.append(f"Missing comic word-pop texture/fx: {fx_img.relative_to(ROOT)}")

if not (RES / "toonphysics_logo.png").exists():
    errors.append("Missing toonphysics_logo.png")

if errors:
    print("ASSET VALIDATION FAILED:")
    for e in errors:
        print(" -", e)
    sys.exit(1)

print(f"ASSET VALIDATION OK: {len(list(RES.rglob('*.json')))} JSONs, {len(pngs)} PNGs, {len(sounds)} OGG sounds, {len(list(JAVA.rglob('*.java')))} Java files.")
