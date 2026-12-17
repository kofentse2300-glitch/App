#!/usr/bin/env python3
"""Validate RigStudio JSON resources, PNG textures, and Mixin references."""
import json
import struct
import sys
from pathlib import Path

root = Path(__file__).resolve().parent.parent
res = root / "src" / "main" / "resources"
java = root / "src" / "main" / "java"
errors = []

for jp in res.rglob("*.json"):
    try:
        json.loads(jp.read_text(encoding="utf-8"))
    except Exception as exc:
        errors.append(f"Invalid JSON {jp}: {exc}")

for pp in res.rglob("*.png"):
    data = pp.read_bytes()
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n":
        errors.append(f"Invalid PNG signature: {pp}")
        continue
    w, h = struct.unpack(">II", data[16:24])
    if w <= 0 or h <= 0:
        errors.append(f"Invalid PNG dimensions {w}x{h}: {pp}")

mixins_path = res / "rigstudio.mixins.json"
if not mixins_path.exists():
    errors.append("Missing rigstudio.mixins.json")
else:
    mc = json.loads(mixins_path.read_text(encoding="utf-8"))
    pkg = mc.get("package", "").replace(".", "/")
    for key in ("mixins", "client", "server"):
        for entry in mc.get(key, []):
            target = java / pkg / (entry.replace(".", "/") + ".java")
            if not target.exists():
                errors.append(f"Missing mixin class: {target}")

for required in [
    res / "META-INF" / "mods.toml",
    res / "pack.mcmeta",
    res / "rigstudio_logo.png",
    res / "assets" / "rigstudio" / "lang" / "en_US.json",
    res / "assets" / "rigstudio" / "models" / "item" / "rigging_wand.json",
    res / "assets" / "rigstudio" / "textures" / "item" / "rigging_wand.png",
    res / "data" / "rigstudio" / "recipes" / "rigging_wand.json",
]:
    if not required.exists():
        errors.append(f"Missing required resource: {required}")

if errors:
    print("ASSET VALIDATION FAILED:")
    for err in errors:
        print(" -", err)
    sys.exit(1)

print("ASSET VALIDATION OK: all JSONs, PNGs, and Mixin entries verified.")
