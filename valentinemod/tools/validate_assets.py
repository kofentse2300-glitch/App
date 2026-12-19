#!/usr/bin/env python3
"""Validates all textures, GeckoLib 3D models (zero UV overlap!), animations, PlayerAnimator JSONs,
and all resource/datapack JSON files for valentinemod."""

import json, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "valentinemod"
DATA = RES / "data" / "valentinemod"

REQUIRED_ARMOR_BONES = {
    "armorHead", "armorBody", "armorRightArm", "armorLeftArm",
    "armorRightLeg", "armorLeftLeg", "armorRightBoot", "armorLeftBoot"
}
VALID_PA_BONES = {"body", "torso", "head", "rightArm", "leftArm", "rightLeg", "leftLeg"}
FACES = ("north", "south", "east", "west", "up", "down")

errors = []
def err(msg): errors.append(msg)

def check_png(p: Path):
    if not p.exists():
        err(f"Missing PNG: {p.relative_to(ROOT)}")
        return None
    b = p.read_bytes()
    if b[:8] != b"\x89PNG\r\n\x1a\n":
        err(f"Invalid PNG signature: {p.relative_to(ROOT)}")
        return None
    w, h = struct.unpack(">II", b[16:24])
    if (w & (w - 1)) != 0 or (h & (h - 1)) != 0 or w == 0 or h == 0:
        err(f"Non-POT PNG {w}x{h}: {p.relative_to(ROOT)}")
    return (w, h)

def check_geo_bundle(geo_name, tex_rel, require_armor=False):
    geo_path = ASSETS / "geo" / f"{geo_name}.geo.json"
    anim_path = ASSETS / "animations" / f"{geo_name}.animation.json"
    tex_path = ASSETS / "textures" / tex_rel
    if not geo_path.exists():
        err(f"Missing geo: {geo_path}")
        return
    gdata = json.loads(geo_path.read_text(encoding="utf-8"))
    geo = gdata["minecraft:geometry"][0]
    desc = geo["description"]
    tw, th = desc["texture_width"], desc["texture_height"]
    dim = check_png(tex_path)
    if dim and dim != (tw, th):
        err(f"{geo_name}: texture {dim} != geo {tw}x{th}")
    check_png(tex_path.with_name(tex_path.stem + "_glowmask.png"))
    bones = geo["bones"]
    bnames = {b["name"] for b in bones}
    if require_armor:
        missing = REQUIRED_ARMOR_BONES - bnames
        if missing:
            err(f"{geo_name}: missing armor bones {missing}")
    used = {}
    overlaps = 0
    for b in bones:
        if "parent" in b and b["parent"] not in bnames:
            err(f"{geo_name}: bone '{b['name']}' missing parent '{b['parent']}'")
        for ci, c in enumerate(b.get("cubes", [])):
            uv = c.get("uv")
            if not isinstance(uv, dict):
                err(f"{geo_name}: cube {b['name']}[{ci}] expected per-face UV dict")
                continue
            for f in FACES:
                if f not in uv:
                    err(f"{geo_name}: cube {b['name']}[{ci}] missing face '{f}'")
                    continue
                fu, fv = uv[f]["uv"]
                fw, fh = uv[f]["uv_size"]
                if fu < 0 or fv < 0 or fw <= 0 or fh <= 0 or fu + fw > tw or fv + fh > th:
                    err(f"{geo_name}: UV out of bounds {b['name']}[{ci}].{f}")
                    continue
                for yy in range(fv, fv + fh):
                    for xx in range(fu, fu + fw):
                        if (xx, yy) in used:
                            overlaps += 1
                        else:
                            used[(xx, yy)] = f"{b['name']}[{ci}].{f}"
    if overlaps:
        err(f"{geo_name}: {overlaps} overlapping UV pixels detected")
    if not anim_path.exists():
        err(f"Missing animation: {anim_path}")
    else:
        adata = json.loads(anim_path.read_text(encoding="utf-8"))
        if "idle" not in adata.get("animations", {}):
            err(f"{geo_name}: missing 'idle' animation")

# 1. Parse all JSON files under src/main/resources
json_count = 0
for jp in RES.rglob("*.json"):
    try:
        json.loads(jp.read_text(encoding="utf-8"))
        json_count += 1
    except Exception as e:
        err(f"Invalid JSON {jp.relative_to(ROOT)}: {e}")

# 2. Check all PNG files
png_count = 0
for pp in (ASSETS / "textures").rglob("*.png"):
    check_png(pp)
    png_count += 1

# 3. Validate GeckoLib models + zero-overlap UVs
check_geo_bundle("cupid_seraph_armor", "armor/cupid_seraph_armor.png", require_armor=True)
check_geo_bundle("cupids_bow", "weapon/cupids_bow.png")
check_geo_bundle("rose_rapier", "weapon/rose_rapier.png")
check_geo_bundle("rose_bouquet", "weapon/rose_bouquet.png")

# 4. Validate PlayerAnimator JSONs
pa_files = list((ASSETS / "player_animation").glob("*.json"))
if len(pa_files) < 7:
    err(f"Expected >= 7 PlayerAnimator JSONs, found {len(pa_files)}")
for paf in pa_files:
    data = json.loads(paf.read_text(encoding="utf-8"))
    anims = data.get("animations", {})
    if paf.stem not in anims:
        err(f"PlayerAnimator {paf.name} missing animation key '{paf.stem}'")
        continue
    for bname in anims[paf.stem].get("bones", {}):
        if bname not in VALID_PA_BONES:
            err(f"PlayerAnimator {paf.name}: unknown bone '{bname}'")

# 5. Validate biome JSON references
biome_path = DATA / "worldgen" / "biome" / "rosepetal_sanctuary.json"
if not biome_path.exists():
    err("Missing biome JSON rosepetal_sanctuary.json")

# 6. Validate lang file completeness
lang_path = ASSETS / "lang" / "en_us.json"
lang = json.loads(lang_path.read_text(encoding="utf-8"))
for required_key in ("biome.valentinemod.rosepetal_sanctuary", "item.valentinemod.cupids_bow",
                     "item.valentinemod.rose_rapier", "item.valentinemod.cupid_chestplate",
                     "effect.valentinemod.charmed", "effect.valentinemod.loves_grace"):
    if required_key not in lang:
        err(f"Missing lang key: {required_key}")

if errors:
    print(f"VALIDATION FAILED ({len(errors)} errors):")
    for e in errors:
        print(" -", e)
    sys.exit(1)

print(f"VALIDATION OK: {json_count} JSONs, {png_count} PNGs, 4 GeckoLib models (0 UV overlaps), {len(pa_files)} PlayerAnimator animations.")
