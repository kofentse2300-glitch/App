import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/grandlinefruits"

VALID_EASINGS = {
    "LINEAR", "CONSTANT", "INSINE", "OUTSINE", "INOUTSINE",
    "INCUBIC", "OUTCUBIC", "INOUTCUBIC", "INQUAD", "OUTQUAD", "INOUTQUAD",
    "INQUART", "OUTQUART", "INOUTQUART", "INQUINT", "OUTQUINT", "INOUTQUINT",
    "INEXPO", "OUTEXPO", "INOUTEXPO", "INCIRC", "OUTCIRC", "INOUTCIRC",
    "INBACK", "OUTBACK", "INOUTBACK", "INELASTIC", "OUTELASTIC", "INOUTELASTIC",
    "INBOUNCE", "OUTBOUNCE", "INOUTBOUNCE", "STEP"
}

errors = []

for path in ROOT.rglob("*.json"):
    try:
        json.loads(path.read_text(encoding="utf-8"))
    except Exception as e:
        errors.append(f"Invalid JSON {path}: {e}")

# Validate PNGs
for png in ["textures/item/gum_gum_fruit.png", "textures/entity/gum_gum_fruit_3d.png",
            "textures/item/straw_hat.png", "textures/armor/straw_hat.png",
            "textures/entity/rubber_attack.png", "textures/misc/vfx_ring.png", "textures/misc/white.png"]:
    p = ASSETS / png
    if not p.exists() or p.stat().st_size < 40 or not p.read_bytes().startswith(b"\x89PNG\r\n\x1a\n"):
        errors.append(f"Invalid or missing PNG: {p}")

# Validate OGG sounds
sounds_file = ASSETS / "sounds.json"
if not sounds_file.exists():
    errors.append("Missing sounds.json")
else:
    sdata = json.loads(sounds_file.read_text(encoding="utf-8"))
    for key, entry in sdata.items():
        for snd in entry.get("sounds", []):
            name = snd.split(":", 1)[-1]
            ogg = ASSETS / "sounds" / f"{name}.ogg"
            if not ogg.exists() or ogg.stat().st_size < 100:
                errors.append(f"Missing or empty sound {ogg} for {key}")

# Validate PlayerAnimator JSONs
pa_files = list((ASSETS / "player_animation").glob("*.json"))
if len(pa_files) < 40:
    errors.append(f"Expected >= 40 player animations, found {len(pa_files)}")

for p in pa_files:
    data = json.loads(p.read_text(encoding="utf-8"))
    if data.get("version") != 3:
        errors.append(f"{p.name}: expected version 3")
    emote = data.get("emote", {})
    end_tick = emote.get("endTick", 0)
    if end_tick <= 0:
        errors.append(f"{p.name}: endTick must be > 0")
    if emote.get("isLoop") and emote.get("returnTick", 0) > end_tick:
        errors.append(f"{p.name}: returnTick > endTick")
    for move in emote.get("moves", []):
        easing = move.get("easing", "linear").upper()
        if easing not in VALID_EASINGS:
            errors.append(f"{p.name}: unknown easing '{easing}'")

# Validate GeckoLib geos
for geo_name in ["gum_gum_fruit.geo.json", "straw_hat.geo.json", "rubber_attack.geo.json"]:
    gp = ASSETS / "geo" / geo_name
    if not gp.exists():
        errors.append(f"Missing geo {gp}")
        continue
    g = json.loads(gp.read_text(encoding="utf-8"))
    bones = {b["name"]: b for b in g["minecraft:geometry"][0]["bones"]}
    if geo_name == "straw_hat.geo.json" and "armorHead" not in bones:
        errors.append("straw_hat.geo.json missing armorHead bone")
    for bname, b in bones.items():
        par = b.get("parent")
        if par and par not in bones:
            errors.append(f"{geo_name}: bone '{bname}' references missing parent '{par}'")

if errors:
    print("\n".join(errors))
    sys.exit(1)

print(f"ASSET CHECK OK: {len(pa_files)} PlayerAnimator animations, 3 GeckoLib 3D models, 6 textures, and OGG sounds verified.")
