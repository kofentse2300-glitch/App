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

errors = []
def err(msg): errors.append(msg)

def check_png(p: Path):
    if not p.exists():
        err(f"Missing PNG: {p.relative_to(ROOT)}")
        return
    b = p.read_bytes()
    if b[:8] != b"\x89PNG\r\n\x1a\n":
        err(f"Invalid PNG signature: {p.relative_to(ROOT)}")
        return
    w, h = struct.unpack(">II", b[16:24])
    if (w & (w - 1)) != 0 or (h & (h - 1)) != 0 or w == 0 or h == 0:
        err(f"Non-POT PNG {w}x{h}: {p.relative_to(ROOT)}")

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

# Sentimonster
for p in (ASSETS/"geo/sentimonster.geo.json", ASSETS/"animations/sentimonster.animation.json"):
    if not p.exists(): err(f"Missing {p.relative_to(ROOT)}")
check_png(ASSETS / "textures" / "entity" / "sentimonster.png")
check_png(ASSETS / "textures" / "entity" / "sentimonster_glowmask.png")

hashes = {}
pa_count = 0
for h in HEROES:
    sg = ASSETS / "geo" / f"suit_{h}.geo.json"
    if not sg.exists():
        err(f"Missing {sg.relative_to(ROOT)}")
    else:
        gdata = json.loads(sg.read_text(encoding="utf-8"))
        bnames = {b["name"] for b in gdata["minecraft:geometry"][0]["bones"]}
        missing_b = REQUIRED_ARMOR_BONES - bnames
        if missing_b: err(f"suit_{h}.geo.json missing bones: {missing_b}")

    for p in (
        ASSETS/"animations"/f"suit_{h}.animation.json",
        ASSETS/"geo"/f"weapon_{h}.geo.json",
        ASSETS/"animations"/f"weapon_{h}.animation.json",
        ASSETS/"models/item"/f"miraculous_{h}.json",
        ASSETS/"models/item"/f"weapon_{h}.json",
        DATA/"recipes"/f"miraculous_{h}.json",
    ):
        if not p.exists(): err(f"Missing {p.relative_to(ROOT)}")

    check_png(ASSETS/"textures/armor"/f"suit_{h}.png")
    check_png(ASSETS/"textures/armor"/f"suit_{h}_glowmask.png")
    check_png(ASSETS/"textures/weapon"/f"weapon_{h}.png")
    check_png(ASSETS/"textures/weapon"/f"weapon_{h}_glowmask.png")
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
        f"transform_{h}", f"run_{h}", f"air_{h}",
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


# Enforce strictly lowercase resource locations under assets/ and data/
for root_dir in (RES / "assets", RES / "data"):
    if root_dir.exists():
        for p in root_dir.rglob("*"):
            rel = p.relative_to(RES).as_posix()
            if rel != rel.lower():
                errors.append(f"uppercase resource path (invalid in MC Java 1.13+): {rel}")

if errors:
    print("ASSET VALIDATION FAILED:")
    for e in errors: print(" -", e)
    sys.exit(1)

print(f"ASSET VALIDATION OK: {len(HEROES)} Miraculouses, {pa_count} unique PlayerAnimator animations, all GeckoLib models/glowmasks/icons/recipes/lang verified.")
