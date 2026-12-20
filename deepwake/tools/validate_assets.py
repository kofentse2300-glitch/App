#!/usr/bin/env python3
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
errors = []

for dirpath, _, filenames in os.walk(RES):
    for name in filenames:
        path = os.path.join(dirpath, name)
        rel = os.path.relpath(path, ROOT)
        if name.endswith(".json") or name.endswith(".mcmeta"):
            try:
                with open(path, "r", encoding="utf-8") as f:
                    json.load(f)
            except Exception as e:
                errors.append(f"Bad JSON {rel}: {e}")
        elif name.endswith(".png"):
            with open(path, "rb") as f:
                hdr = f.read(8)
            if hdr != b"\x89PNG\r\n\x1a\n":
                errors.append(f"Bad PNG header {rel}")
        elif name.endswith(".vsh") or name.endswith(".fsh"):
            with open(path, "r", encoding="utf-8") as f:
                src = f.read()
            if "void main" not in src:
                errors.append(f"Shader missing void main(): {rel}")

for required in [
    "assets/deepwake/geo/entity/kraken_tentacle.geo.json",
    "assets/deepwake/geo/entity/megalodon.geo.json",
    "assets/deepwake/geo/entity/giant_piranha.geo.json",
    "assets/deepwake/geo/entity/abyssal_manta.geo.json",
    "assets/deepwake/geo/item/deepsea_rod.geo.json",
    "assets/deepwake/geo/item/tranq_shotgun.geo.json",
    "assets/deepwake/geo/item/tranq_sniper.geo.json",
    "assets/deepwake/geo/item/harpoon_gun.geo.json",
    "assets/deepwake/animations/entity/kraken_tentacle.animation.json",
    "assets/deepwake/animations/item/deepsea_rod.animation.json",
    "assets/deepwake/shaders/deepwake_pack.json",
    "assets/deepwake/shaders/core/deepwake_ocean.json",
    "data/deepwake/worldgen/world_preset/deepwake_ocean.json",
    "data/minecraft/worldgen/world_preset/normal.json",
    "data/deepwake/recipes/tranq_dart_piranha.json",
    "META-INF/mods.toml",
]:
    if not os.path.isfile(os.path.join(RES, required)):
        errors.append(f"Missing required resource: {required}")

if errors:
    print("ASSET VALIDATION FAILED:")
    for e in errors:
        print(" -", e)
    sys.exit(1)

print("ASSET VALIDATION PASSED: all v2 GeckoLib entity/item paths, textures, shaders & worldgen presets valid.")
