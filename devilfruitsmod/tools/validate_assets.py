#!/usr/bin/env python3
"""
Strict validator for Grand Line: Devil Fruits (Forge 1.20.1 / GeckoLib 4.4.9 / PlayerAnimator).
"""
import json
import re
import struct
import sys
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "devilfruitsmod"
JAVA_SRC = ROOT / "src" / "main" / "java"

VALID_PA_BONES = {
    "body", "head", "torso", "rightArm", "leftArm",
    "rightLeg", "leftLeg", "rightItem", "leftItem", "cape",
}

errors = []


def check_png(path: Path):
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        errors.append(f"PNG bad signature: {path}")
        return
    pos = 8
    w = h = 0
    while pos < len(data):
        length = struct.unpack(">I", data[pos : pos + 4])[0]
        tag = data[pos + 4 : pos + 8]
        chunk = data[pos + 8 : pos + 8 + length]
        crc = struct.unpack(">I", data[pos + 8 + length : pos + 12 + length])[0]
        calc = zlib.crc32(tag + chunk) & 0xFFFFFFFF
        if crc != calc:
            errors.append(f"PNG bad CRC in {tag}: {path}")
        if tag == b"IHDR":
            w, h = struct.unpack(">II", chunk[:8])
        pos += 12 + length
    if w <= 0 or h <= 0 or (w & (w - 1)) != 0 or (h & (h - 1)) != 0:
        errors.append(f"PNG non-power-of-two {w}x{h}: {path}")


def check_geo(path: Path):
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("format_version") != "1.12.0":
        errors.append(f"Geo unexpected format_version: {path}")
    for geom in data.get("minecraft:geometry", []):
        desc = geom["description"]
        tw, th = desc["texture_width"], desc["texture_height"]
        bones = geom["bones"]
        names = {b["name"] for b in bones}
        for b in bones:
            parent = b.get("parent")
            if parent and parent not in names:
                errors.append(f"Geo {path.name}: bone '{b['name']}' missing parent '{parent}'")
            for ci, c in enumerate(b.get("cubes", [])):
                uv = c.get("uv")
                if isinstance(uv, dict):
                    for face, fd in uv.items():
                        u, v = fd["uv"]
                        uw, vh = fd["uv_size"]
                        if u < 0 or v < 0 or u + uw > tw or v + vh > th:
                            errors.append(
                                f"Geo {path.name}: {b['name']}[{ci}].{face} UV out of bounds ({u},{v},{uw},{vh} vs {tw}x{th})"
                            )
    return names


def check_player_anim(path: Path):
    data = json.loads(path.read_text(encoding="utf-8"))
    anims = data.get("animations", {})
    expected = path.stem
    if expected not in anims:
        errors.append(f"PlayerAnim {path.name}: missing animation key '{expected}'")
        return
    a = anims[expected]
    length = a.get("animation_length", 0)
    if length <= 0:
        errors.append(f"PlayerAnim {path.name}: non-positive animation_length")
    for bone, chs in a.get("bones", {}).items():
        if bone not in VALID_PA_BONES:
            errors.append(f"PlayerAnim {path.name}: invalid bone '{bone}'")
        for ch_name, kfs in chs.items():
            if not isinstance(kfs, dict) or not kfs:
                errors.append(f"PlayerAnim {path.name}: empty channel {bone}.{ch_name}")


def main():
    # 1. All JSON files parse cleanly
    json_count = 0
    for jf in (ROOT / "src" / "main" / "resources").rglob("*.json"):
        json_count += 1
        try:
            json.loads(jf.read_text(encoding="utf-8"))
        except Exception as e:
            errors.append(f"Bad JSON {jf}: {e}")
    # pack.mcmeta
    try:
        pm = (ROOT / "src" / "main" / "resources" / "pack.mcmeta").read_text(encoding="utf-8")
        json.loads(pm.replace("${mod_name}", "Test"))
    except Exception as e:
        errors.append(f"Bad pack.mcmeta: {e}")

    # 2. All PNGs valid
    pngs = list(ASSETS.rglob("*.png"))
    for p in pngs:
        check_png(p)

    # 3. All Geo models + matching GeckoLib animations
    geo_bones = {}
    for g in (ASSETS / "geo").glob("*.geo.json"):
        stem = g.name.replace(".geo.json", "")
        geo_bones[stem] = check_geo(g)

    for a in (ASSETS / "animations").glob("*.animation.json"):
        stem = a.name.replace(".animation.json", "")
        if stem not in geo_bones:
            errors.append(f"Animation without geo: {a.name}")
            continue
        ad = json.loads(a.read_text(encoding="utf-8"))
        for aname, adata in ad.get("animations", {}).items():
            for bname in adata.get("bones", {}).keys():
                if bname not in geo_bones[stem]:
                    errors.append(f"GeoAnim {a.name}.{aname}: missing bone '{bname}'")

    # 4. All PlayerAnimator animations
    pa_files = list((ASSETS / "player_animation").glob("*.json"))
    pa_names = {p.stem for p in pa_files}
    for p in pa_files:
        check_player_anim(p)

    # 5. Cross-check Java references to animation strings & textures & geo files
    if JAVA_SRC.exists():
        java_text = "\n".join(f.read_text(encoding="utf-8") for f in JAVA_SRC.rglob("*.java"))
        ignore_literals = {"gear4_bounce", "gear4_snake"}
        for ref in re.findall(r'"((?:luffy|gear\d|transform|combo|ability)_[a-z0-9_]+[a-z0-9])"', java_text):
            if ref in ignore_literals:
                continue
            if ref not in pa_names:
                errors.append(f"Java references missing player_animation: '{ref}'")
        for prefix in ("combo_base_", "combo_g2_", "combo_g3_", "combo_b4_", "combo_s4_", "combo_g5_"):
            for step in range(1, 5):
                if f"{prefix}{step}" not in pa_names:
                    errors.append(f"Missing combo player_animation: '{prefix}{step}'")
        for ref in re.findall(r'"((?:geo|textures|animations)/[a-z0-9_/.]+)"', java_text):
            if not (ASSETS / ref).exists():
                errors.append(f"Java references missing asset: '{ref}'")

    if errors:
        print(f"ASSET VALIDATION FAILED ({len(errors)} errors):")
        for e in errors[:80]:
            print("  -", e)
        sys.exit(1)

    print(
        f"ASSETS OK: {json_count} JSON files, {len(pngs)} PNGs, "
        f"{len(geo_bones)} GeckoLib models, {len(pa_files)} PlayerAnimator animations verified."
    )


if __name__ == "__main__":
    main()
