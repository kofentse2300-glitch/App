#!/usr/bin/env python3
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "yonkofruits")

REQUIRED_MODELS = [
    "devil_fruit_3d", "nika_avatar", "nika_fist", "dragon_beast", "dragon_hybrid",
    "magnet_mech", "magnet_cannon", "magnet_bull", "phoenix_beast", "phoenix_hybrid",
    "tornado_vortex", "beam_bolt", "shockwave_ring"
]

REQUIRED_PLAYER_ANIMS = [
    "nika_idle", "nika_run", "nika_punch", "nika_transform", "nika_drum",
    "dragon_idle", "dragon_fly", "dragon_breath", "dragon_slam", "dragon_transform",
    "magnet_idle", "magnet_repel", "magnet_attract", "magnet_railgun", "magnet_transform",
    "phoenix_idle", "phoenix_fly", "phoenix_dive", "phoenix_heal", "phoenix_transform"
]

errors = []


def check_json(path):
    if not os.path.exists(path):
        errors.append(f"MISSING: {path}")
        return None
    try:
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:
        errors.append(f"INVALID JSON {path}: {e}")
        return None


def check_png(path):
    if not os.path.exists(path):
        errors.append(f"MISSING PNG: {path}")
        return
    with open(path, "rb") as f:
        sig = f.read(8)
    if sig != b"\x89PNG\r\n\x1a\n":
        errors.append(f"INVALID PNG HEADER: {path}")


for m in REQUIRED_MODELS:
    geo = check_json(os.path.join(RES, "geo", f"{m}.geo.json"))
    if geo and (geo.get("format_version") != "1.12.0" or "minecraft:geometry" not in geo):
        errors.append(f"BAD GEO SCHEMA: {m}.geo.json")
    anim = check_json(os.path.join(RES, "animations", f"{m}.animation.json"))
    if anim and (anim.get("format_version") != "1.8.0" or not anim.get("animations")):
        errors.append(f"BAD ANIM SCHEMA: {m}.animation.json")
    if m == "devil_fruit_3d":
        for fruit in ["gum_nika", "dragon", "magnet", "phoenix"]:
            check_png(os.path.join(RES, "textures", "entity", f"fruit_{fruit}.png"))
    else:
        check_png(os.path.join(RES, "textures", "entity", f"{m}.png"))

for pa in REQUIRED_PLAYER_ANIMS:
    data = check_json(os.path.join(RES, "player_animation", f"{pa}.json"))
    if data and (data.get("format_version") != "1.8.0" or pa not in data.get("animations", {})):
        errors.append(f"BAD PLAYER ANIM: {pa}.json")

check_png(os.path.join(RES, "textures", "item", "sea_prism_shard.png"))
lang = check_json(os.path.join(RES, "lang", "en_us.json"))
if lang:
    for key in [
        "item.yonkofruits.gum_nika_fruit",
        "item.yonkofruits.dragon_fruit",
        "item.yonkofruits.magnet_fruit",
        "item.yonkofruits.phoenix_fruit",
        "item.yonkofruits.sea_prism_shard"
    ]:
        if key not in lang:
            errors.append(f"MISSING LANG KEY: {key}")

if errors:
    for err in errors:
        print(err)
    sys.exit(1)

print(f"ASSETS OK: {len(REQUIRED_MODELS)} geo models, {len(REQUIRED_MODELS)} anim files, {len(REQUIRED_PLAYER_ANIMS)} player animations, all PNGs & lang verified.")
