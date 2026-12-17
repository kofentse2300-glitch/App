#!/usr/bin/env python3
"""Validates all JSON, GeckoLib geometry, animations, PNGs, glowmasks, shaders, and mixins."""
import json
import pathlib
import struct
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/portalgun"
errors = []

# 1. Validate all JSON files parse cleanly
for p in sorted(RES.rglob("*.json")):
    try:
        json.loads(p.read_text(encoding="utf-8"))
    except Exception as e:
        errors.append(f"Invalid JSON {p.relative_to(ROOT)}: {e}")

# 2. Validate pack.mcmeta
try:
    json.loads((RES / "pack.mcmeta").read_text(encoding="utf-8"))
except Exception as e:
    errors.append(f"Invalid pack.mcmeta: {e}")

# 3. Validate GeckoLib geometry & bone hierarchy
geo_file = ASSETS / "geo/portal_gun.geo.json"
bone_names = set()
if geo_file.exists():
    geo = json.loads(geo_file.read_text(encoding="utf-8"))
    entries = geo.get("minecraft:geometry", [])
    if not entries:
        errors.append("portal_gun.geo.json missing minecraft:geometry")
    else:
        desc = entries[0].get("description", {})
        tw, th = desc.get("texture_width", 0), desc.get("texture_height", 0)
        bones = entries[0].get("bones", [])
        for b in bones:
            name = b.get("name")
            if name in bone_names:
                errors.append(f"Duplicate bone name: {name}")
            bone_names.add(name)
        for b in bones:
            parent = b.get("parent")
            if parent and parent not in bone_names:
                errors.append(f"Bone {b['name']} references missing parent {parent}")
            for ci, c in enumerate(b.get("cubes", [])):
                uv = c.get("uv")
                if isinstance(uv, dict):
                    for face, fd in uv.items():
                        u, v = fd["uv"]
                        uw, vh = fd["uv_size"]
                        if u < 0 or v < 0 or u + uw > tw or v + vh > th:
                            errors.append(f"UV out of bounds in {b['name']}[{ci}].{face}")
        print(f"Geo OK: {len(bones)} bones, {sum(len(b.get('cubes', [])) for b in bones)} cubes, {tw}x{th}")
else:
    errors.append("Missing geo/portal_gun.geo.json")

# 4. Validate animations reference only real bones
anim_file = ASSETS / "animations/portal_gun.animation.json"
if anim_file.exists():
    anim = json.loads(anim_file.read_text(encoding="utf-8"))
    anims = anim.get("animations", {})
    for req in ("idle", "fire_blue", "fire_orange", "reload"):
        if req not in anims:
            errors.append(f"Missing required animation: {req}")
    for aname, adata in anims.items():
        for bname in adata.get("bones", {}):
            if bname not in bone_names:
                errors.append(f"Animation '{aname}' references unknown bone '{bname}'")
    print(f"Animations OK: {sorted(anims.keys())}")
else:
    errors.append("Missing animations/portal_gun.animation.json")

# 5. Validate PNG textures & glowmasks exist and are 256x256 valid PNGs
def png_size(path: pathlib.Path):
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError("Bad PNG signature")
    return struct.unpack("!II", data[16:24])

for variant in ("idle", "blue", "orange"):
    for suffix in ("", "_glowmask"):
        tp = ASSETS / f"textures/item/portal_gun_{variant}{suffix}.png"
        if not tp.exists():
            errors.append(f"Missing texture: {tp.relative_to(ROOT)}")
        else:
            w, h = png_size(tp)
            if (w, h) != (256, 256):
                errors.append(f"Texture {tp.name} is {w}x{h}, expected 256x256")
print("Textures OK: 6 PNGs (3 variants + 3 glowmasks, 256x256)")

# 6. Validate shader files & mixins exist
for sf in ("portal_view.json", "portal_view.vsh", "portal_view.fsh"):
    if not (ASSETS / "shaders/core" / sf).exists():
        errors.append(f"Missing shader file: {sf}")

mixins_cfg = json.loads((RES / "portalgun.mixins.json").read_text(encoding="utf-8"))
pkg = mixins_cfg["package"].replace(".", "/")
for section in ("mixins", "client", "server"):
    for cls in mixins_cfg.get(section, []):
        jp = ROOT / "src/main/java" / pkg / (cls.replace(".", "/") + ".java")
        if not jp.exists():
            errors.append(f"Mixin class missing: {jp.relative_to(ROOT)}")

# 7. Check no token accidentally leaked inside repo files
for p in ROOT.rglob("*"):
    if p.is_file() and p.suffix in (".java", ".json", ".gradle", ".properties", ".toml", ".yml", ".py", ".md"):
        txt = p.read_text(encoding="utf-8", errors="ignore")
        if ("ghp" + "_") in txt:
            errors.append(f"SECRET LEAK DETECTED in {p.relative_to(ROOT)}")

if errors:
    print("VALIDATION FAILED:")
    for e in errors:
        print("  -", e)
    sys.exit(1)

print("ALL ASSET VALIDATION CHECKS PASSED!")
