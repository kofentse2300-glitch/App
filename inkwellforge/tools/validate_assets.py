import json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "inkwellforge")
DATA = os.path.join(RES, "data", "inkwellforge")

errors = []
checked = 0

def check_json(path):
    global checked
    if not os.path.isfile(path):
        errors.append(f"MISSING JSON: {path}")
        return
    try:
        with open(path, "r") as f:
            json.load(f)
        checked += 1
    except Exception as e:
        errors.append(f"INVALID JSON: {path} -> {e}")

def check_png(path):
    global checked
    if not os.path.isfile(path):
        errors.append(f"MISSING PNG: {path}")
        return
    with open(path, "rb") as f:
        sig = f.read(8)
    if sig != b"\x89PNG\r\n\x1a\n":
        errors.append(f"INVALID PNG HEADER: {path}")
        return
    checked += 1

for bid in ("baron_root", "brass_automaton", "king_roller"):
    check_json(os.path.join(ASSETS, "geo", f"{bid}.geo.json"))
    check_json(os.path.join(ASSETS, "animations", f"{bid}.animation.json"))
    check_png(os.path.join(ASSETS, "textures", "entity", f"{bid}.png"))

for wid in ("peashooter", "spread", "chaser", "lobber"):
    check_json(os.path.join(ASSETS, "geo", f"weapon_{wid}.geo.json"))
    check_png(os.path.join(ASSETS, "textures", "item", f"weapon_{wid}.png"))

check_json(os.path.join(ASSETS, "animations", "cup_weapon.animation.json"))

for clip in (
    "cup_idle", "cup_run", "cup_jump", "cup_fall", "cup_duck",
    "cup_shoot_peashooter", "cup_shoot_spread", "cup_shoot_chaser", "cup_shoot_lobber",
    "cup_dash", "cup_parry", "cup_frontflip_parry", "cup_ex_blast", "cup_super_beam",
    "cup_super_aura", "cup_super_phantom", "cup_hurt", "cup_victory"
):
    check_json(os.path.join(ASSETS, "player_animation", f"{clip}.json"))

for p in ("stage_far.png", "stage_mid.png", "stage_curtain.png"):
    check_png(os.path.join(ASSETS, "textures", "parallax", p))

for b in (
    "white.png",
    "baron_root_far.png", "baron_root_mid.png",
    "brass_automaton_far.png", "brass_automaton_mid.png",
    "king_roller_far.png", "king_roller_mid.png"):
    check_png(os.path.join(ASSETS, "textures", "backdrop", b))
check_json(os.path.join(RES, "inkwellforge.mixins.json"))
check_png(os.path.join(RES, "inkwellforge_logo.png"))
check_json(os.path.join(ASSETS, "lang", "en_us.json"))
check_json(os.path.join(DATA, "dimension", "inkwell_arena.json"))
check_json(os.path.join(DATA, "dimension_type", "inkwell_arena.json"))
check_json(os.path.join(DATA, "recipes", "contract_kit.json"))

# Check every json across resources parses cleanly
for dirpath, _, filenames in os.walk(RES):
    for fn in filenames:
        if fn.endswith(".json"):
            check_json(os.path.join(dirpath, fn))

if errors:
    print(f"ASSET VALIDATION FAILED ({len(errors)} errors):")
    for e in errors:
        print("  -", e)
    sys.exit(1)

print(f"ASSET VALIDATION OK: {checked} files verified with 0 errors!")
