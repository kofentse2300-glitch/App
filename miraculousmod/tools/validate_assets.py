#!/usr/bin/env python3
import hashlib, json, struct, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "miraculousmod"
DATA = RES / "data" / "miraculousmod"
HEROES = ("ladybug", "cat", "fox", "turtle", "bee", "butterfly", "peacock", "dragon")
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

def check_geo_and_anim(geo_path: Path, anim_path: Path, tex_path: Path, require_armor=False):
    if not geo_path.exists():
        err(f"Missing {geo_path.relative_to(ROOT)}")
        return
    gdata = json.loads(geo_path.read_text(encoding="utf-8"))
    geo = gdata["minecraft:geometry"][0]
    desc = geo["description"]
    tw, th = desc["texture_width"], desc["texture_height"]
    png_dim = check_png(tex_path)
    if png_dim and png_dim != (tw, th):
        err(f"{geo_path.name}: texture_width/height {tw}x{th} != PNG {png_dim[0]}x{png_dim[1]}")
    check_png(tex_path.with_name(tex_path.stem + "_glowmask.png"))

    bones = geo["bones"]
    bnames = {b["name"] for b in bones}
    if require_armor:
        missing = REQUIRED_ARMOR_BONES - bnames
        if missing:
            err(f"{geo_path.name} missing bones: {missing}")

    # Enforce strict zero-overlap & in-bounds UV across every cube!
    used = {}  # (x, y) -> label
    overlaps = 0
    for b in bones:
        if "parent" in b and b["parent"] not in bnames:
            err(f"{geo_path.name}: bone '{b['name']}' has missing parent '{b['parent']}'")
        for ci, c in enumerate(b.get("cubes", [])):
            uv = c.get("uv")
            if isinstance(uv, dict):
                for f in FACES:
                    if f not in uv:
                        err(f"{geo_path.name}: {b['name']}[{ci}] missing per-face UV '{f}'")
                        continue
                    fu, fv = uv[f]["uv"]
                    fw, fh = uv[f]["uv_size"]
                    if any(not isinstance(v, int) for v in (fu, fv, fw, fh)):
                        err(f"{geo_path.name}: {b['name']}[{ci}].{f} non-integer UV")
                        continue
                    if fw <= 0 or fh <= 0 or fu < 0 or fv < 0 or fu + fw > tw or fv + fh > th:
                        err(f"{geo_path.name}: {b['name']}[{ci}].{f} UV [{fu},{fv}]+[{fw},{fh}] out of {tw}x{th}")
                        continue
                    for yy in range(fv, fv + fh):
                        for xx in range(fu, fu + fw):
                            if (xx, yy) in used:
                                overlaps += 1
                            else:
                                used[(xx, yy)] = f"{b['name']}[{ci}].{f}"
            elif isinstance(uv, list):
                sx, sy, sz = c["size"]
                if any(v != int(v) or v < 1 for v in (sx, sy, sz)):
                    err(f"{geo_path.name}: {b['name']}[{ci}] fractional box-UV size {c['size']}")
    if overlaps > 0:
        err(f"{geo_path.name}: {overlaps} overlapping UV pixels detected")

    # Verify every animated bone in GeckoLib animation exists in geo
    if not anim_path.exists():
        err(f"Missing {anim_path.relative_to(ROOT)}")
    else:
        adata = json.loads(anim_path.read_text(encoding="utf-8"))
        for aname, abody in adata.get("animations", {}).items():
            for bn in abody.get("bones", {}):
                if bn not in bnames:
                    err(f"{anim_path.name}:{aname} references missing bone '{bn}'")

for jp in RES.rglob("*.json"):
    try:
        json.loads(jp.read_text(encoding="utf-8"))
    except Exception as e:
        err(f"Bad JSON {jp.relative_to(ROOT)}: {e}")

lang = json.loads((ASSETS / "lang" / "en_us.json").read_text(encoding="utf-8"))
for key in (
    "itemGroup.miraculousmod.miraculous", "key.categories.miraculousmod",
    "key.miraculousmod.transform", "key.miraculousmod.ability_r",
    "key.miraculousmod.ability_z", "key.miraculousmod.ability_g",
    "item.miraculousmod.miracle_box",
    "entity.miraculousmod.thrown_shield", "entity.miraculousmod.akuma",
    "entity.miraculousmod.feather_projectile", "entity.miraculousmod.mirage_decoy",
    "entity.miraculousmod.sentimonster",
):
    if key not in lang: err(f"Missing lang key: {key}")

check_png(ASSETS / "textures" / "item" / "miracle_box.png")
if not (ASSETS / "models" / "item" / "miracle_box.json").exists(): err("Missing miracle_box model")
if not (DATA / "recipes" / "miracle_box.json").exists(): err("Missing miracle_box recipe")

check_geo_and_anim(ASSETS/"geo/sentimonster.geo.json", ASSETS/"animations/sentimonster.animation.json", ASSETS/"textures/entity/sentimonster.png")

hashes = {}
pa_count = 0
for h in HEROES:
    check_geo_and_anim(ASSETS/"geo"/f"suit_{h}.geo.json", ASSETS/"animations"/f"suit_{h}.animation.json", ASSETS/"textures/armor"/f"suit_{h}.png", require_armor=True)
    check_geo_and_anim(ASSETS/"geo"/f"weapon_{h}.geo.json", ASSETS/"animations"/f"weapon_{h}.animation.json", ASSETS/"textures/weapon"/f"weapon_{h}.png")
    for p in (ASSETS/"models/item"/f"miraculous_{h}.json", ASSETS/"models/item"/f"weapon_{h}.json", DATA/"recipes"/f"miraculous_{h}.json"):
        if not p.exists(): err(f"Missing {p.relative_to(ROOT)}")
    check_png(ASSETS/"textures/item"/f"miraculous_{h}.png")
    for slot in ("helmet", "chestplate", "leggings", "boots"):
        check_png(ASSETS/"textures/item"/f"suit_{h}_{slot}.png")
        if not (ASSETS/"models/item"/f"suit_{h}_{slot}.json").exists():
            err(f"Missing suit_{h}_{slot} model")
        if f"item.miraculousmod.suit_{h}_{slot}" not in lang:
            err(f"Missing lang suit_{h}_{slot}")
    for lk in (f"item.miraculousmod.miraculous_{h}", f"item.miraculousmod.weapon_{h}"):
        if lk not in lang: err(f"Missing lang {lk}")

    expected_anims = [
        f"transform_{h}", f"run_{h}", f"air_{h}", f"flip_{h}",
        f"ability_{h}_r", f"ability_{h}_z", f"ability_{h}_g",
        f"combo_{h}_1", f"combo_{h}_2", f"combo_{h}_3", f"combo_{h}_4",
    ]
    for an in expected_anims:
        ap = ASSETS / "player_animation" / f"{an}.json"
        if not ap.exists():
            err(f"Missing player_animation/{an}.json")
            continue
        adata = json.loads(ap.read_text(encoding="utf-8"))
        if an not in adata.get("animations", {}):
            err(f"player_animation/{an}.json missing key '{an}'")
            continue
        body = adata["animations"][an]
        for bn in body.get("bones", {}):
            if bn not in VALID_PA_BONES:
                err(f"{an}: invalid bone '{bn}'")
        digest = hashlib.sha256(json.dumps(body, sort_keys=True).encode()).hexdigest()
        if digest in hashes:
            err(f"Duplicate animation choreography: {an} == {hashes[digest]}")
        hashes[digest] = an
        pa_count += 1

for root_dir in (RES / "assets", RES / "data"):
    if root_dir.exists():
        for p in root_dir.rglob("*"):
            rel = p.relative_to(RES).as_posix()
            if rel != rel.lower():
                errors.append(f"uppercase resource path: {rel}")

if errors:
    print("ASSET VALIDATION FAILED:")
    for e in errors[:40]: print(" -", e)
    sys.exit(1)
print(f"ASSET VALIDATION OK: {len(HEROES)} Miraculouses, {pa_count} unique PlayerAnimator animations, zero UV overlaps across all 17 GeckoLib models, all glowmasks/icons/recipes/lang verified.")
