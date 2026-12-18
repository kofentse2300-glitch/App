"""Skins for every race and monster, painted by code onto the vanilla humanoid / quadruped UV layouts."""
import os, random
from PIL import Image

A = "src/main/resources/assets/saintfrontier"


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def regions(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def fill(img, rect, c, rng=None, jitter=0):
    x, y, w, h = rect
    for j in range(y, y + h):
        for i in range(x, x + w):
            f = 1.0 + (rng.uniform(-jitter, jitter) if rng and jitter else 0)
            img.putpixel((i, j), shade(c, f))


def px(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c)


RACES = {
    #            skin          hair variants (3)                      outfit variants (3)                 accent
    "human": ("#e0b088", ["#4a2c1a", "#c9a14a", "#2b2b33"], ["#3a5f9c", "#8a3a3a", "#4a7a4a"], "#e9c46a"),
    "dragonkin": ("#c86a2c", ["#2a1a14", "#7a2a1a", "#d8c08a"], ["#5a2a1a", "#3a3a48", "#7a4a1a"], "#f2c14e"),
    "fishman": ("#4ea6a0", ["#1a4a58", "#2a6a50", "#3a3a6a"], ["#2a5a7a", "#3a6a5a", "#5a4a2a"], "#bfe6e0"),
    "merfolk": ("#9ad6d8", ["#e06a9a", "#6ad0c0", "#a08ae0"], ["#c04a7a", "#4a8ac0", "#4ac09a"], "#fff2c8"),
    "oni": ("#c8423a", ["#1a1418", "#3a2a5a", "#e8e0d0"], ["#2a2a36", "#5a2a2a", "#2a4a3a"], "#f0d060"),
    "elf": ("#f0d8c0", ["#e8d890", "#b8d8f0", "#c89a58"], ["#3a7a4a", "#e8e8d8", "#4a6aa8"], "#d8e8a8"),
    "dark_elf": ("#7a6a9a", ["#e8e8f0", "#c0c0d8", "#8a5ac8"], ["#2a2036", "#3a2a4a", "#1a2a3a"], "#a888e8"),
    "saint": ("#f4f1ea", ["#f4f1ea"] * 3, ["#f4f1ea"] * 3, "#e9c46a"),
}


def paint_person(race, variant, path):
    skin, hairs, outfits, accent = RACES[race]
    skin, hair, outfit, accent = rgb(skin), rgb(hairs[variant]), rgb(outfits[variant]), rgb(accent)
    rng = random.Random(hash((race, variant)) & 0xFFFF)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    head = regions(0, 0, 8, 8, 8)
    body = regions(16, 16, 8, 12, 4)
    arm = regions(40, 16, 4, 12, 4)
    leg = regions(0, 16, 4, 12, 4)
    saint = race == "saint"
    for k, r in head.items():
        fill(img, r, skin, rng, 0.04)
    # hair: top, back, and the upper rows of the sides
    fill(img, head["top"], hair, rng, 0.08)
    fill(img, head["back"], hair, rng, 0.08)
    for side in ("left", "right"):
        x, y, w, h = head[side]
        fill(img, (x, y, w, 3), hair, rng, 0.08)
    x, y, w, h = head["front"]
    fill(img, (x, y, w, 2), hair, rng, 0.08)
    if variant == 1:
        fill(img, (x, y + 2, 1, 1), hair)
        fill(img, (x + w - 1, y + 2, 1, 1), hair)
    # face
    eye = rgb("#f0e060") if race in ("oni", "dragonkin") else rgb("#1a1a2a") if race != "dark_elf" else rgb("#e04a7a")
    if race == "merfolk":
        eye = rgb("#2a4a8a")
    for ex in (x + 1, x + 5):
        px(img, ex, y + 4, rgb("#ffffff"))
        px(img, ex + 1, y + 4, eye)
        px(img, ex, y + 3, shade(hair, 0.8))
        px(img, ex + 1, y + 3, shade(hair, 0.8))
    px(img, x + 3, y + 6, shade(skin, 0.7))
    px(img, x + 4, y + 6, shade(skin, 0.7))
    if race == "oni":
        for i in range(2):
            px(img, x + 2, y + 7 - i * 0, rgb("#f4f0e0"))
            px(img, x + 5, y + 7, rgb("#f4f0e0"))
    if race in ("fishman", "merfolk"):
        for (cx, cy) in [(x, y + 5), (x, y + 6), (x + 7, y + 5), (x + 7, y + 6)]:
            px(img, cx, cy, shade(skin, 0.6))
    # clothing
    for k, r in body.items():
        fill(img, r, outfit, rng, 0.05)
    bx, by, bw, bh = body["front"]
    fill(img, (bx, by, bw, 1), accent)
    fill(img, (bx + 3, by, 2, bh), accent) if not saint else None
    fill(img, (bx, by + bh - 3, bw, 1), shade(accent, 0.85))
    for k, r in arm.items():
        fill(img, r, skin, rng, 0.04)
        x2, y2, w2, h2 = r
        if k in ("front", "back", "left", "right"):
            fill(img, (x2, y2, w2, 6 if not saint else h2), outfit, rng, 0.05)
    for k, r in leg.items():
        fill(img, r, shade(outfit, 0.7), rng, 0.05)
        x2, y2, w2, h2 = r
        if k in ("front", "back", "left", "right"):
            fill(img, (x2, y2 + h2 - 3, w2, 3), shade(outfit, 0.45) if not saint else outfit)
    if race == "oni":
        # tiger-stripe waistcloth
        for k in ("front", "back"):
            x2, y2, w2, h2 = body[k]
            for i in range(0, w2, 2):
                fill(img, (x2 + i, y2 + h2 - 4, 1, 3), rgb("#f0d060"))
    if race in ("fishman",):
        for r in list(arm.values()) + list(leg.values()):
            x2, y2, w2, h2 = r
            for _ in range(5):
                px(img, x2 + rng.randrange(w2), y2 + rng.randrange(h2), shade(skin, 0.7))
    if race == "dragonkin":
        for r in list(arm.values()) + list(leg.values()):
            x2, y2, w2, h2 = r
            for j in range(y2 + 6, y2 + h2, 3):
                for i in range(x2, x2 + w2):
                    if (i + j) % 2 == 0:
                        px(img, i, j, shade(skin, 0.82))
    if saint:
        # robe covers everything; the mask hides the whole face
        for k, r in leg.items():
            fill(img, r, outfit, rng, 0.03)
        for k, r in arm.items():
            fill(img, r, outfit, rng, 0.03)
        for k, r in head.items():
            fill(img, r, outfit, rng, 0.02)
        fx, fy, fw, fh = head["front"]
        fill(img, (fx, fy, fw, fh), rgb("#fbfaf6"))
        fill(img, (fx + 1, fy + 3, 2, 1), rgb("#1a1a24"))
        fill(img, (fx + 5, fy + 3, 2, 1), rgb("#1a1a24"))
        fill(img, (fx + 3, fy + 4, 2, 3), rgb("#c0392b"))
        fill(img, (fx, fy, fw, 1), accent)
        fill(img, (body["front"][0], body["front"][1], 8, 12), outfit)
        fill(img, (body["front"][0] + 3, body["front"][1], 2, 12), accent)
        fill(img, (body["front"][0], body["front"][1] + 9, 8, 1), accent)
    # ---- extras ----
    horn = rgb("#f4f0e0") if race == "oni" else shade(skin, 0.7) if race == "dragonkin" else rgb("#cccccc")
    fill(img, (0, 32, 8, 6), horn)
    for i in range(0, 8, 2):
        px(img, i, 33, shade(horn, 0.8))
    ear = shade(skin, 0.97)
    fill(img, (10, 32, 8, 3), ear)
    fin = shade(skin, 0.85) if race != "merfolk" else rgb(hairs[variant])
    fill(img, (0, 44, 14, 11), fin)
    for i in range(0, 14, 2):
        px(img, i, 46, shade(fin, 1.2))
    wing = shade(skin, 0.75)
    fill(img, (24, 32, 22, 15), wing, rng, 0.06)
    for i in range(24, 46, 3):
        for j in range(32, 47):
            px(img, i, j, shade(wing, 0.7)) if (j % 2 == 0) else None
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ---------------------------------------------------------------- monsters
MON = {
    # base, accent, eye
    "drowned_fishman": ("#4a7a6a", "#9ad0b8", "#9affd0"), "deep_husk": ("#2a3a5a", "#5a7aa8", "#60d0ff"),
    "frost_wolf": ("#c8d8e8", "#8aa8c8", "#60a0ff"), "snow_wyrmling": ("#9ac0d8", "#e8f4ff", "#ffe060"),
    "stone_golem": ("#7a7a80", "#4a4a52", "#ff9a40"), "thorn_sprite": ("#4a9a4a", "#a8e060", "#fff080"),
    "rotwood_stalker": ("#5a4028", "#3a5a2a", "#a0ff60"), "ember_imp": ("#c04020", "#ffa030", "#ffee60"),
    "bone_oni": ("#d8d0b8", "#8a2a1a", "#ff4020"), "haunt": ("#b8c8f0", "#6a7ab8", "#ffffff"),
    "eldritch_eye": ("#5a2a7a", "#c070ff", "#ffff80"), "void_crawler": ("#1a1228", "#7a40c8", "#ff40c0"),
    "kraken": ("#3a2a7a", "#58b8d8", "#ffd040"), "glacierfang": ("#d8ecf8", "#7ab0d8", "#70c8ff"),
    "heartwood_wraith": ("#3a2a1a", "#4aa040", "#c8ff60"), "old_oni_warlord": ("#2a1a22", "#c03020", "#ff6030"),
    "eldritch_watcher": ("#2a1040", "#a050ff", "#fff060"), "void_herald": ("#0a0714", "#7a38d0", "#ff40ff"),
}


def paint_monster(name, path):
    base, accent, eye = (rgb(c) for c in MON[name])
    rng = random.Random(hash(name) & 0xFFFF)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(64):
            f = 1.0 + rng.uniform(-0.08, 0.08)
            c = base
            if (x // 3 + y // 3) % 3 == 0:
                c = shade(base, 0.85)
            if (x * 7 + y * 3) % 11 == 0:
                c = accent
            img.putpixel((x, y), shade(c, f))
    # head front is at (8,8) 8x8
    for ex in (9, 13):
        for dy in (11, 12):
            px(img, ex, dy, eye)
            px(img, ex + 1, dy, eye)
        px(img, ex, 10, shade(base, 0.5))
        px(img, ex + 1, 10, shade(base, 0.5))
    for i in range(10, 14):
        px(img, i, 14, shade(base, 0.4))
    if name in ("bone_oni", "ember_imp"):
        for i in (9, 13):
            px(img, i, 14, rgb("#f4f0e0"))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def all_entities():
    for race in RACES:
        for v in range(3):
            paint_person(race, v, f"{A}/textures/entity/npc/{race}_{v}.png")
    for m in MON:
        paint_monster(m, f"{A}/textures/entity/monster/{m}.png")
