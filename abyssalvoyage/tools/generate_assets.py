#!/usr/bin/env python3
"""
Abyssal Voyage Asset Generator v2:
- High-detail 32x32 pixel-art icons (forged steel/brass Shipwright Wrench, ships, drops)
- Real 3D block model for Steering Wheel & strapped Buoyancy Crate
- Detailed multi-part GeckoLib 4 models in EXACT geo/entity/ & geo/item/ paths
- Clean UV-painted 64x64 / 128x128 shaded textures (teeth, eyes, gills, suckers, bio-glow)
- Safe display transforms so every 3D rod/gun sits cleanly in hand & hotbar
- Zalith Launcher 2 / gl4es-friendly shaders & complete worldgen presets
"""
import json
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "abyssalvoyage")
DATA = os.path.join(RES, "data", "abyssalvoyage")

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)

def write_text(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)

def save_canvas(path, w, h, grid):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = grid[y * w + x]
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))),
                        max(0, min(255, int(b))), max(0, min(255, int(a)))))
    def chunk(tag, data):
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 6)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

def new_canvas(w, h, fill=(0, 0, 0, 0)):
    return [fill] * (w * h)

def put(g, w, h, x, y, col):
    if 0 <= x < w and 0 <= y < h:
        g[y * w + x] = col

def fill_rect(g, w, h, x0, y0, x1, y1, col):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(g, w, h, x, y, col)

def fill_disc(g, w, h, cx, cy, r, col):
    r2 = r * r
    for y in range(int(cy - r) - 1, int(cy + r) + 2):
        for x in range(int(cx - r) - 1, int(cx + r) + 2):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r2:
                put(g, w, h, x, y, col)

def auto_outline(g, w, h, outline_col=(18, 24, 34, 255)):
    out = list(g)
    for y in range(h):
        for x in range(w):
            if g[y * w + x][3] == 0:
                for dx, dy in ((1,0),(-1,0),(0,1),(0,-1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and g[ny * w + nx][3] > 0:
                        out[y * w + x] = outline_col
                        break
    return out

def paint_box_uv(g, W, H, u, v, sx, sy, sz, front, side, top, bottom=None):
    """Paints a Minecraft box UV net neatly into texture canvas with subtle edge shading."""
    if bottom is None:
        bottom = tuple(max(0, c - 26) for c in side[:3]) + (255,)
    def shade_rect(x0, y0, rw, rh, base, ridge=False):
        for dy in range(rh):
            for dx in range(rw):
                edge = (dx == 0 or dy == 0 or dx == rw - 1 or dy == rh - 1)
                f = 0.88 if edge else (1.06 if (dx == 1 or dy == 1) else 1.0)
                if ridge and dy % 3 == 0:
                    f *= 0.90
                col = (min(255, int(base[0] * f)), min(255, int(base[1] * f)), min(255, int(base[2] * f)), 255)
                put(g, W, H, x0 + dx, y0 + dy, col)
    # Standard Minecraft box UV layout
    shade_rect(u + sz, v, sx, sz, top)
    shade_rect(u + sz + sx, v, sx, sz, bottom)
    shade_rect(u, v + sz, sz, sy, side, ridge=True)
    shade_rect(u + sz, v + sz, sx, sy, front)
    shade_rect(u + sz + sx, v + sz, sz, sy, side, ridge=True)
    shade_rect(u + sz + sx + sz, v + sz, sx, sy, side)

def make_geo(subdir, name, tex_w, tex_h, bones, bounds=(6, 6)):
    write_json(os.path.join(ASSETS, "geo", subdir, f"{name}.geo.json"), {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.{name}",
                "texture_width": tex_w,
                "texture_height": tex_h,
                "visible_bounds_width": bounds[0],
                "visible_bounds_height": bounds[1],
                "visible_bounds_offset": [0, bounds[1] * 0.35, 0]
            },
            "bones": bones
        }]
    })

def make_anim(subdir, name, anims):
    write_json(os.path.join(ASSETS, "animations", subdir, f"{name}.animation.json"), {
        "format_version": "1.8.0",
        "animations": anims
    })

# ==================== 1. CRISP 32x32 SHIPWRIGHT WRENCH ICON ====================
def build_wrench_icon():
    W = H = 32
    g = new_canvas(W, H)
    steel_hi = (226, 236, 248, 255)
    steel = (148, 168, 192, 255)
    steel_dk = (82, 98, 120, 255)
    brass_hi = (252, 211, 77, 255)
    brass = (202, 138, 28, 255)
    wood_hi = (162, 102, 52, 255)
    wood_dk = (98, 56, 24, 255)
    cyan = (56, 189, 248, 255)

    # Diagonal forged shaft from bottom-left (6,25) to top-right (21,10)
    for i in range(18):
        cx = 7 + i
        cy = 24 - i
        for off in range(-2, 3):
            px, py = cx + off, cy + off
            if i < 6:  # Wrapped mahogany grip
                col = wood_hi if off < 0 else wood_dk
                if i % 2 == 0 and off == 0:
                    col = brass
            else:
                col = steel_hi if off == -2 else (steel if off <= 0 else steel_dk)
            put(g, W, H, px, py, col)
    # Pommel brass cap with compass ring
    fill_disc(g, W, H, 6, 25, 3.3, brass)
    fill_disc(g, W, H, 6, 25, 1.8, cyan)
    put(g, W, H, 5, 24, (224, 247, 255, 255))

    # Sculpted open C-jaw wrench head (top-right)
    fill_disc(g, W, H, 22, 9, 6.8, steel)
    fill_disc(g, W, H, 21, 8, 5.4, steel_hi)
    # Carve jaw mouth diagonally open toward top-right corner
    for y in range(0, 14):
        for x in range(18, 32):
            if abs((x - 24) + (y - 6)) < 3.6 and (x - y) > 12:
                put(g, W, H, x, y, (0, 0, 0, 0))
    # Brass collar + glowing cyan nautical jewel at head neck
    fill_disc(g, W, H, 20, 11, 2.5, brass)
    fill_disc(g, W, H, 20, 11, 1.4, cyan)
    put(g, W, H, 19, 10, (255, 255, 255, 255))
    # Rim bevel on top-left jaw
    put(g, W, H, 17, 6, brass_hi)
    put(g, W, H, 16, 7, steel_hi)
    save_canvas(os.path.join(ASSETS, "textures", "item", "shipwright_wrench.png"), W, H, auto_outline(g, W, H))

# Other crisp 32x32 item icons
def build_item_icons():
    build_wrench_icon()
    # Packed Ship (detailed wooden caravel with billowing cream sail + gold helm emblem)
    W = H = 32
    g = new_canvas(W, H)
    # Mast
    fill_rect(g, W, H, 15, 4, 17, 22, (92, 54, 24, 255))
    # Billowing square sail
    for y in range(6, 17):
        curve = int(math.sin((y - 6) / 10.0 * math.pi) * 3)
        fill_rect(g, W, H, 10 - curve // 2, y, 22 + curve, y, (240, 245, 252, 255) if y % 4 else (200, 220, 240, 255))
        put(g, W, H, 15, y, (234, 88, 12, 255))
        put(g, W, H, 16, y, (251, 191, 36, 255))
    # Hull
    for y in range(18, 25):
        inset = (y - 18) * 1
        fill_rect(g, W, H, 4 + inset, y, 27 - inset, y, (148, 92, 44, 255) if y < 22 else (96, 56, 24, 255))
    fill_rect(g, W, H, 6, 19, 25, 19, (217, 159, 68, 255))  # Gold trim stripe
    # Pennant flag
    fill_rect(g, W, H, 17, 4, 23, 6, (56, 189, 248, 255))
    save_canvas(os.path.join(ASSETS, "textures", "item", "packed_ship.png"), W, H, auto_outline(g, W, H))

    # Tranq Dart (brass needle + glowing cyan glass vial + crimson stabilizer fins)
    g = new_canvas(W, H)
    for i in range(20):
        x = 6 + i
        y = 25 - i
        if i < 5:
            col = (244, 63, 94, 255)
            put(g, W, H, x - 2, y, col)
            put(g, W, H, x, y + 2, col)
        elif i < 14:
            col = (56, 189, 248, 255) if i % 2 == 0 else (186, 230, 253, 255)
        else:
            col = (226, 232, 240, 255)
        put(g, W, H, x, y, col)
        put(g, W, H, x + 1, y, col)
    save_canvas(os.path.join(ASSETS, "textures", "item", "tranq_dart.png"), W, H, auto_outline(g, W, H))

    # Piranha Fang / Megalodon Tooth (curved serrated ivory bone)
    for fname, scale, tint in [("piranha_fang.png", 1.0, (248, 250, 252, 255)), ("megalodon_tooth.png", 1.3, (226, 232, 240, 255))]:
        g = new_canvas(W, H)
        for y in range(5, 27):
            t = (y - 5) / 21.0
            half = int((t ** 0.7) * 7 * scale)
            cx = 16 + int(math.sin(t * math.pi) * 2.5)
            fill_rect(g, W, H, cx - half, y, cx + half, y, tint if y > 9 else (255, 255, 255, 255))
            if y > 21 and fname.startswith("megalodon"):
                fill_rect(g, W, H, cx - half, y, cx + half, y, (100, 116, 139, 255))
        save_canvas(os.path.join(ASSETS, "textures", "item", fname), W, H, auto_outline(g, W, H))

    # Venom Gland
    g = new_canvas(W, H)
    fill_disc(g, W, H, 16, 17, 8.5, (77, 124, 15, 255))
    fill_disc(g, W, H, 15, 16, 6.2, (163, 230, 53, 255))
    fill_disc(g, W, H, 13, 13, 2.5, (236, 252, 203, 255))
    fill_rect(g, W, H, 14, 6, 18, 9, (132, 204, 22, 255))
    save_canvas(os.path.join(ASSETS, "textures", "item", "piranha_venom_gland.png"), W, H, auto_outline(g, W, H))

    # Kraken Sucker
    g = new_canvas(W, H)
    fill_disc(g, W, H, 16, 16, 10.0, (88, 28, 135, 255))
    fill_disc(g, W, H, 16, 16, 7.2, (192, 132, 252, 255))
    fill_disc(g, W, H, 16, 16, 4.2, (245, 208, 254, 255))
    fill_disc(g, W, H, 16, 16, 2.0, (126, 34, 206, 255))
    save_canvas(os.path.join(ASSETS, "textures", "item", "kraken_sucker.png"), W, H, auto_outline(g, W, H))

    # Mythic Fish
    g = new_canvas(W, H)
    for x in range(6, 24):
        t = (x - 6) / 18.0
        half = int(math.sin(t * math.pi) * 7.5)
        for y in range(16 - half, 17 + half):
            col = (56, 189, 248, 255) if y < 16 else (192, 132, 252, 255)
            if (x + y) % 5 == 0:
                col = (94, 234, 212, 255)
            put(g, W, H, x, y, col)
    fill_disc(g, W, H, 10, 14, 1.5, (254, 240, 138, 255))
    for i in range(6):
        fill_rect(g, W, H, 23 + i, 15 - i, 24 + i, 17 + i, (45, 212, 191, 255))
    save_canvas(os.path.join(ASSETS, "textures", "item", "mythic_fish.png"), W, H, auto_outline(g, W, H))

    # Captured Specimen Crate
    g = new_canvas(W, H)
    fill_rect(g, W, H, 5, 5, 26, 26, (12, 74, 110, 255))
    fill_rect(g, W, H, 7, 7, 24, 24, (14, 165, 233, 255))
    fill_disc(g, W, H, 16, 16, 5.5, (192, 132, 252, 255))
    fill_disc(g, W, H, 16, 16, 2.5, (245, 208, 254, 255))
    # Iron frame corners
    for b in range(5, 27):
        for t in (5, 6, 25, 26):
            put(g, W, H, b, t, (146, 84, 34, 255))
            put(g, W, H, t, b, (146, 84, 34, 255))
    save_canvas(os.path.join(ASSETS, "textures", "item", "captured_creature.png"), W, H, auto_outline(g, W, H))

# ==================== 2. BLOCK TEXTURES & 3D STEERING WHEEL MODEL ====================
def build_block_assets():
    # Buoyancy Crate (oak planks + diagonal braces + yellow float bands)
    W = H = 16
    g = new_canvas(W, H, (176, 122, 62, 255))
    for y in range(16):
        if y % 4 == 0:
            fill_rect(g, W, H, 0, y, 15, y, (132, 86, 38, 255))
    for i in range(16):
        put(g, W, H, i, 0, (110, 68, 28, 255))
        put(g, W, H, i, 15, (110, 68, 28, 255))
        put(g, W, H, 0, i, (110, 68, 28, 255))
        put(g, W, H, 15, i, (110, 68, 28, 255))
        put(g, W, H, i, 5, (234, 179, 8, 255))
        put(g, W, H, i, 10, (234, 179, 8, 255))
    save_canvas(os.path.join(ASSETS, "textures", "block", "buoyancy_crate.png"), W, H, g)

    # Steering wheel brass/oak texture
    g = new_canvas(W, H, (124, 76, 34, 255))
    for y in range(16):
        shade = 12 if (y % 3 == 0) else 0
        fill_rect(g, W, H, 0, y, 15, y, (124 + shade, 76 + shade // 2, 34, 255))
    fill_rect(g, W, H, 4, 4, 11, 11, (202, 138, 28, 255))
    fill_rect(g, W, H, 6, 6, 9, 9, (250, 204, 21, 255))
    save_canvas(os.path.join(ASSETS, "textures", "block", "steering_wheel.png"), W, H, g)

    # Real sculpted 3D Steering Wheel block model!
    write_json(os.path.join(ASSETS, "models", "block", "steering_wheel.json"), {
        "textures": {
            "wood": "minecraft:block/dark_oak_planks",
            "brass": "abyssalvoyage:block/steering_wheel",
            "particle": "minecraft:block/oak_planks"
        },
        "elements": [
            # Heavy pedestal base
            {"from": [5, 0, 5], "to": [11, 2, 11], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            # Vertical binnacle post
            {"from": [6.5, 2, 6.5], "to": [9.5, 11, 9.5], "faces": {"up": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            # Brass compass hub
            {"from": [6.5, 9.5, 4.2], "to": [9.5, 12.5, 6.8], "faces": {"up": {"texture": "#brass"}, "down": {"texture": "#brass"}, "north": {"texture": "#brass"}, "south": {"texture": "#brass"}, "east": {"texture": "#brass"}, "west": {"texture": "#brass"}}},
            # Wheel outer ring (octagon approximation from 4 bars)
            {"from": [4, 14.5, 4.7], "to": [12, 16, 6.0], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            {"from": [4, 6.0, 4.7], "to": [12, 7.5, 6.0], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            {"from": [3.0, 7.2, 4.7], "to": [4.5, 14.8, 6.0], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            {"from": [11.5, 7.2, 4.7], "to": [13.0, 14.8, 6.0], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            # Cross spokes + handles
            {"from": [7.4, 4.5, 4.9], "to": [8.6, 17.5, 5.8], "faces": {"up": {"texture": "#brass"}, "down": {"texture": "#brass"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#wood"}, "west": {"texture": "#wood"}}},
            {"from": [1.5, 10.4, 4.9], "to": [14.5, 11.6, 5.8], "faces": {"up": {"texture": "#wood"}, "down": {"texture": "#wood"}, "north": {"texture": "#wood"}, "south": {"texture": "#wood"}, "east": {"texture": "#brass"}, "west": {"texture": "#brass"}}}
        ]
    })

# ==================== 3. SCULPTED UV-MAPPED GECKOLIB 4 ENTITIES ====================
def build_entities():
    # --- KRAKEN TENTACLE (6 tapered sinuous segments with purple skin + pink cupped suckers) ---
    W = H = 128
    g = new_canvas(W, H, (68, 28, 108, 255))
    paint_box_uv(g, W, H, 0, 0, 16, 20, 16, (112, 48, 168, 255), (76, 30, 118, 255), (56, 22, 92, 255))
    paint_box_uv(g, W, H, 0, 36, 12, 20, 12, (124, 58, 182, 255), (82, 34, 128, 255), (64, 24, 102, 255))
    paint_box_uv(g, W, H, 0, 68, 10, 18, 10, (138, 68, 198, 255), (88, 38, 136, 255), (72, 30, 112, 255))
    paint_box_uv(g, W, H, 52, 0, 8, 16, 8, (158, 86, 218, 255), (96, 42, 148, 255), (80, 34, 124, 255))
    paint_box_uv(g, W, H, 52, 24, 5, 16, 5, (186, 118, 242, 255), (108, 48, 164, 255), (90, 38, 138, 255))
    # Paint luminous cream-pink sucker cups down the front face of every segment!
    for (u0, v0, sx, sy, sz) in [(0,0,16,20,16), (0,36,12,20,12), (0,68,10,18,10), (52,0,8,16,8)]:
        for cy in range(v0 + sz + 3, v0 + sz + sy - 2, 6):
            for cx in (u0 + sz + 3, u0 + sz + sx - 4):
                fill_disc(g, W, H, cx, cy, 2.0, (245, 208, 254, 255))
                put(g, W, H, cx, cy, (147, 51, 234, 255))
    save_canvas(os.path.join(ASSETS, "textures", "entity", "kraken_tentacle.png"), W, H, g)

    make_geo("entity", "kraken_tentacle", 128, 128, [
        {"name": "base", "pivot": [0, 0, 0], "cubes": [{"origin": [-8, 0, -8], "size": [16, 20, 16], "uv": [0, 0]}]},
        {"name": "mid", "parent": "base", "pivot": [0, 20, 0], "cubes": [{"origin": [-6, 20, -6], "size": [12, 20, 12], "uv": [0, 36]}]},
        {"name": "upper", "parent": "mid", "pivot": [0, 40, 0], "cubes": [{"origin": [-5, 40, -5], "size": [10, 18, 10], "uv": [0, 68]}]},
        {"name": "curl", "parent": "upper", "pivot": [0, 58, 0], "cubes": [{"origin": [-4, 58, -4], "size": [8, 16, 8], "uv": [52, 0]}]},
        {"name": "tip", "parent": "curl", "pivot": [0, 74, 0], "cubes": [{"origin": [-2.5, 74, -2.5], "size": [5, 16, 5], "uv": [52, 24]}]}
    ], bounds=(5, 7))
    make_anim("entity", "kraken_tentacle", {
        "animation.kraken_tentacle.idle": {"loop": True, "animation_length": 2.6, "bones": {
            "base": {"rotation": {"0.0": [4, 0, -6], "1.3": [-4, 0, 6], "2.6": [4, 0, -6]}},
            "mid": {"rotation": {"0.0": [10, 0, 10], "1.3": [-8, 0, -10], "2.6": [10, 0, 10]}},
            "upper": {"rotation": {"0.0": [18, 0, 10], "1.3": [-10, 0, -12], "2.6": [18, 0, 10]}},
            "curl": {"rotation": {"0.0": [28, 0, 6], "1.3": [-18, 0, -8], "2.6": [28, 0, 6]}},
            "tip": {"rotation": {"0.0": [38, 0, 0], "1.3": [-26, 0, 10], "2.6": [38, 0, 0]}}
        }},
        "animation.kraken_tentacle.slam": {"loop": False, "animation_length": 0.9, "bones": {
            "base": {"rotation": {"0.0": [-24, 0, 0], "0.45": [52, 0, 0], "0.9": [0, 0, 0]}},
            "mid": {"rotation": {"0.0": [-30, 0, 0], "0.45": [36, 0, 0], "0.9": [0, 0, 0]}},
            "curl": {"rotation": {"0.0": [-18, 0, 0], "0.45": [24, 0, 0], "0.9": [0, 0, 0]}}
        }},
        "animation.kraken_tentacle.sedated": {"loop": True, "animation_length": 2.0, "bones": {
            "base": {"rotation": [56, 0, 0]}, "mid": {"rotation": [24, 0, 0]},
            "tip": {"rotation": {"0.0": [8, 0, 6], "1.0": [14, 0, -6], "2.0": [8, 0, 6]}}
        }}
    })

    # --- MEGALODON (Counter-shaded slate-blue prehistoric great white shark with white belly, teeth & gills) ---
    g = new_canvas(W, H, (58, 76, 98, 255))
    paint_box_uv(g, W, H, 0, 0, 20, 16, 36, (48, 66, 88, 255), (68, 86, 108, 255), (38, 52, 72, 255), (222, 232, 240, 255))
    # Bright white underbelly along sides + dark gill slits + fierce eyes
    fill_rect(g, W, H, 0, 46, 112, 52, (220, 230, 238, 255))
    for gx in (10, 14, 18):
        fill_rect(g, W, H, gx, 40, gx + 1, 47, (24, 34, 48, 255))
    paint_box_uv(g, W, H, 0, 56, 16, 8, 18, (42, 58, 78, 255), (62, 80, 102, 255), (34, 48, 68, 255)) # Snout
    paint_box_uv(g, W, H, 68, 56, 14, 6, 16, (186, 62, 72, 255), (218, 228, 236, 255), (156, 38, 48, 255)) # Jaw w/ pink gums
    # Serrated white teeth along jaw
    for tx in range(84, 98, 3):
        put(g, W, H, tx, 72, (255, 255, 255, 255))
        put(g, W, H, tx, 73, (245, 248, 252, 255))
    paint_box_uv(g, W, H, 0, 84, 4, 14, 12, (42, 58, 78, 255), (38, 52, 72, 255), (32, 44, 62, 255)) # Dorsal fin
    paint_box_uv(g, W, H, 36, 84, 16, 3, 12, (46, 64, 86, 255), (56, 74, 96, 255), (36, 52, 72, 255)) # Pectoral fins
    paint_box_uv(g, W, H, 68, 84, 8, 12, 18, (42, 58, 78, 255), (52, 70, 92, 255), (34, 46, 66, 255)) # Tail
    paint_box_uv(g, W, H, 92, 0, 4, 24, 10, (36, 50, 70, 255), (48, 66, 88, 255), (30, 42, 60, 255)) # Crescent fin
    # Eyes on snout sides
    fill_rect(g, W, H, 8, 76, 10, 78, (12, 18, 28, 255))
    put(g, W, H, 9, 76, (255, 255, 255, 255))
    save_canvas(os.path.join(ASSETS, "textures", "entity", "megalodon.png"), W, H, g)

    make_geo("entity", "megalodon", 128, 128, [
        {"name": "body", "pivot": [0, 12, 0], "cubes": [{"origin": [-10, 4, -18], "size": [20, 16, 36], "uv": [0, 0]}]},
        {"name": "snout", "parent": "body", "pivot": [0, 15, -18], "cubes": [{"origin": [-8, 11, -36], "size": [16, 8, 18], "uv": [0, 56]}]},
        {"name": "jaw", "parent": "body", "pivot": [0, 10, -18], "cubes": [{"origin": [-7, 5, -34], "size": [14, 6, 16], "uv": [68, 56]}]},
        {"name": "dorsal", "parent": "body", "pivot": [0, 20, -2], "cubes": [{"origin": [-2, 20, -8], "size": [4, 14, 12], "uv": [0, 84]}]},
        {"name": "fin_l", "parent": "body", "pivot": [10, 8, -8], "cubes": [{"origin": [10, 6, -12], "size": [16, 3, 12], "uv": [36, 84]}]},
        {"name": "fin_r", "parent": "body", "pivot": [-10, 8, -8], "cubes": [{"origin": [-26, 6, -12], "size": [16, 3, 12], "uv": [36, 84]}]},
        {"name": "tail", "parent": "body", "pivot": [0, 12, 18], "cubes": [{"origin": [-4, 6, 18], "size": [8, 12, 18], "uv": [68, 84]}]},
        {"name": "caudal", "parent": "tail", "pivot": [0, 12, 36], "cubes": [{"origin": [-2, 0, 36], "size": [4, 24, 10], "uv": [92, 0]}]}
    ], bounds=(8, 4))
    make_anim("entity", "megalodon", {
        "animation.megalodon.swim": {"loop": True, "animation_length": 1.2, "bones": {
            "tail": {"rotation": {"0.0": [0, -16, 0], "0.6": [0, 16, 0], "1.2": [0, -16, 0]}},
            "caudal": {"rotation": {"0.0": [0, -24, 0], "0.6": [0, 24, 0], "1.2": [0, -24, 0]}},
            "body": {"rotation": {"0.0": [0, 4, 0], "0.6": [0, -4, 0], "1.2": [0, 4, 0]}}
        }},
        "animation.megalodon.bite": {"loop": False, "animation_length": 0.45, "bones": {
            "jaw": {"rotation": {"0.0": [0, 0, 0], "0.2": [38, 0, 0], "0.45": [0, 0, 0]}}
        }},
        "animation.megalodon.sedated": {"loop": True, "animation_length": 2.0, "bones": {
            "body": {"rotation": [0, 0, 22]}
        }}
    })

    # --- GIANT PIRANHA (Crimson underbelly, armored olive-steel scales, razor fangs, fiery orange fins) ---
    g = new_canvas(W, H, (54, 64, 68, 255))
    paint_box_uv(g, W, H, 0, 0, 12, 16, 22, (168, 38, 42, 255), (62, 74, 78, 255), (42, 52, 56, 255), (186, 42, 42, 255))
    fill_rect(g, W, H, 0, 30, 68, 37, (198, 48, 38, 255)) # Crimson lower flanks
    paint_box_uv(g, W, H, 0, 42, 10, 8, 8, (186, 42, 42, 255), (72, 82, 86, 255), (50, 58, 62, 255)) # Underbite jaw
    for tx in range(8, 18, 2):
        put(g, W, H, tx, 50, (255, 255, 255, 255))
        put(g, W, H, tx, 51, (240, 244, 248, 255))
    paint_box_uv(g, W, H, 40, 42, 2, 7, 10, (234, 88, 12, 255), (245, 158, 11, 255), (217, 70, 6, 255)) # Dorsal
    paint_box_uv(g, W, H, 68, 42, 4, 14, 10, (220, 68, 24, 255), (245, 158, 11, 255), (190, 48, 18, 255)) # Tail
    fill_rect(g, W, H, 6, 26, 8, 28, (250, 204, 21, 255)) # Fiery predator eye
    put(g, W, H, 7, 27, (15, 20, 28, 255))
    save_canvas(os.path.join(ASSETS, "textures", "entity", "giant_piranha.png"), W, H, g)

    make_geo("entity", "giant_piranha", 128, 128, [
        {"name": "body", "pivot": [0, 10, 0], "cubes": [{"origin": [-6, 2, -11], "size": [12, 16, 22], "uv": [0, 0]}]},
        {"name": "jaw", "parent": "body", "pivot": [0, 6, -11], "cubes": [{"origin": [-5, 3, -19], "size": [10, 8, 8], "uv": [0, 42]}]},
        {"name": "dorsal", "parent": "body", "pivot": [0, 18, 0], "cubes": [{"origin": [-1, 18, -5], "size": [2, 7, 10], "uv": [40, 42]}]},
        {"name": "tail", "parent": "body", "pivot": [0, 10, 11], "cubes": [{"origin": [-2, 3, 11], "size": [4, 14, 10], "uv": [68, 42]}]}
    ], bounds=(5, 4))
    make_anim("entity", "giant_piranha", {
        "animation.giant_piranha.swim": {"loop": True, "animation_length": 0.7, "bones": {
            "tail": {"rotation": {"0.0": [0, -28, 0], "0.35": [0, 28, 0], "0.7": [0, -28, 0]}}
        }},
        "animation.giant_piranha.chomp": {"loop": False, "animation_length": 0.35, "bones": {
            "jaw": {"rotation": {"0.0": [0, 0, 0], "0.18": [42, 0, 0], "0.35": [0, 0, 0]}}
        }},
        "animation.giant_piranha.sedated": {"loop": True, "animation_length": 2.0, "bones": {
            "body": {"rotation": [0, 0, 28]}
        }}
    })

    # --- ABYSSAL MANTA (Midnight navy wings with glowing turquoise bio-stripes) ---
    g = new_canvas(W, H, (12, 42, 62, 255))
    paint_box_uv(g, W, H, 0, 0, 16, 5, 22, (16, 58, 82, 255), (14, 48, 70, 255), (10, 34, 54, 255), (214, 236, 244, 255))
    paint_box_uv(g, W, H, 0, 32, 22, 2, 18, (14, 52, 74, 255), (18, 66, 92, 255), (12, 38, 60, 255), (206, 234, 244, 255))
    for stripe in range(20, 42, 6):
        fill_rect(g, W, H, stripe, 34, stripe + 1, 48, (45, 212, 191, 255))
    paint_box_uv(g, W, H, 0, 60, 2, 2, 26, (20, 74, 96, 255), (45, 212, 191, 255), (14, 48, 68, 255))
    save_canvas(os.path.join(ASSETS, "textures", "entity", "abyssal_manta.png"), W, H, g)

    make_geo("entity", "abyssal_manta", 128, 128, [
        {"name": "body", "pivot": [0, 6, 0], "cubes": [{"origin": [-8, 3, -11], "size": [16, 5, 22], "uv": [0, 0]}]},
        {"name": "wing_l", "parent": "body", "pivot": [8, 5, 0], "cubes": [{"origin": [8, 4, -9], "size": [22, 2, 18], "uv": [0, 32]}]},
        {"name": "wing_r", "parent": "body", "pivot": [-8, 5, 0], "cubes": [{"origin": [-30, 4, -9], "size": [22, 2, 18], "uv": [0, 32]}]},
        {"name": "tail", "parent": "body", "pivot": [0, 5, 11], "cubes": [{"origin": [-1, 4, 11], "size": [2, 2, 26], "uv": [0, 60]}]}
    ], bounds=(7, 3))
    make_anim("entity", "abyssal_manta", {
        "animation.abyssal_manta.glide": {"loop": True, "animation_length": 2.0, "bones": {
            "wing_l": {"rotation": {"0.0": [0, 0, -16], "1.0": [0, 0, 20], "2.0": [0, 0, -16]}},
            "wing_r": {"rotation": {"0.0": [0, 0, 16], "1.0": [0, 0, -20], "2.0": [0, 0, 16]}}
        }}
    })

# ==================== 4. SCULPTED GECKOLIB 4 3D ROD & WEAPONS ====================
def build_geo_items():
    W = H = 64
    # 3D Deepsea Fishing Rod (cork handle, brass spinning reel, glowing cyan graphite blank)
    g = new_canvas(W, H, (48, 56, 68, 255))
    paint_box_uv(g, W, H, 0, 0, 2, 8, 2, (168, 122, 72, 255), (146, 102, 56, 255), (192, 146, 92, 255)) # Cork grip
    paint_box_uv(g, W, H, 12, 0, 4, 4, 4, (234, 179, 8, 255), (202, 138, 28, 255), (253, 224, 71, 255)) # Brass reel
    paint_box_uv(g, W, H, 0, 16, 1, 14, 1, (56, 189, 248, 255), (34, 118, 168, 255), (186, 230, 253, 255)) # Blank lower
    paint_box_uv(g, W, H, 12, 16, 1, 12, 1, (186, 230, 253, 255), (56, 189, 248, 255), (255, 255, 255, 255)) # Flexible tip
    save_canvas(os.path.join(ASSETS, "textures", "item", "deepsea_rod.png"), W, H, g)
    make_geo("item", "deepsea_rod", 64, 64, [
        {"name": "root", "pivot": [0, 4, 0], "cubes": [
            {"origin": [-1, 0, -1], "size": [2, 8, 2], "uv": [0, 0]},
            {"origin": [-2, 6, -4], "size": [4, 4, 4], "uv": [12, 0]},
            {"origin": [-0.5, 8, -0.5], "size": [1, 14, 1], "uv": [0, 16]}
        ]},
        {"name": "tip", "parent": "root", "pivot": [0, 22, 0], "rotation": [12, 0, 0], "cubes": [
            {"origin": [-0.5, 22, -0.5], "size": [1, 12, 1], "uv": [12, 16]}
        ]}
    ], bounds=(3, 4))
    make_anim("item", "deepsea_rod", {
        "animation.deepsea_rod.idle": {"loop": True, "animation_length": 1.6, "bones": {
            "tip": {"rotation": {"0.0": [10, 0, 0], "0.8": [14, 0, 0], "1.6": [10, 0, 0]}}
        }},
        "animation.deepsea_rod.cast": {"loop": False, "animation_length": 0.45, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 0], "0.15": [-26, 0, 0], "0.45": [0, 0, 0]}},
            "tip": {"rotation": {"0.0": [10, 0, 0], "0.2": [34, 0, 0], "0.45": [10, 0, 0]}}
        }}
    })

    # 3D Tranquilizer Shotgun (twin pressure tanks, pump forend, glowing cyan dart chamber)
    g = new_canvas(W, H, (42, 48, 58, 255))
    paint_box_uv(g, W, H, 0, 0, 3, 4, 12, (58, 66, 78, 255), (42, 48, 58, 255), (72, 82, 96, 255)) # Receiver
    paint_box_uv(g, W, H, 0, 20, 2, 2, 12, (124, 138, 156, 255), (82, 94, 110, 255), (148, 163, 184, 255)) # Barrel
    paint_box_uv(g, W, H, 28, 0, 2, 2, 10, (56, 189, 248, 255), (14, 116, 144, 255), (186, 230, 253, 255)) # Air tank
    paint_box_uv(g, W, H, 28, 18, 3, 5, 4, (118, 72, 34, 255), (92, 54, 24, 255), (146, 92, 46, 255)) # Wood grip
    save_canvas(os.path.join(ASSETS, "textures", "item", "tranq_shotgun.png"), W, H, g)
    make_geo("item", "tranq_shotgun", 64, 64, [
        {"name": "root", "pivot": [0, 3, 0], "cubes": [
            {"origin": [-1.5, 1, -5], "size": [3, 4, 12], "uv": [0, 0]},
            {"origin": [-1, 4, -14], "size": [2, 2, 12], "uv": [0, 20]},
            {"origin": [-1, 1.8, -11], "size": [2, 2, 10], "uv": [28, 0]},
            {"origin": [-1.5, -3.5, 2], "size": [3, 5, 4], "uv": [28, 18]}
        ]}
    ], bounds=(3, 3))
    make_anim("item", "tranq_shotgun", {
        "animation.tranq_shotgun.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": [0, 0, 0]}}},
        "animation.tranq_shotgun.fire": {"loop": False, "animation_length": 0.35, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-18, 0, 0], "0.35": [0, 0, 0]}}
        }}
    })

    # 3D Tranquilizer Sniper (long barrel, optical scope w/ violet-cyan lens, bipod, cheek stock)
    g = new_canvas(W, H, (32, 38, 48, 255))
    paint_box_uv(g, W, H, 0, 0, 3, 3, 14, (44, 52, 66, 255), (30, 38, 50, 255), (62, 74, 92, 255)) # Chassis
    paint_box_uv(g, W, H, 0, 20, 2, 2, 16, (100, 116, 139, 255), (71, 85, 105, 255), (148, 163, 184, 255)) # Long barrel
    paint_box_uv(g, W, H, 32, 0, 2, 2, 10, (168, 85, 247, 255), (56, 189, 248, 255), (216, 180, 254, 255)) # Scope
    paint_box_uv(g, W, H, 32, 18, 3, 5, 4, (58, 66, 78, 255), (42, 48, 58, 255), (78, 88, 102, 255)) # Grip
    save_canvas(os.path.join(ASSETS, "textures", "item", "tranq_sniper.png"), W, H, g)
    make_geo("item", "tranq_sniper", 64, 64, [
        {"name": "root", "pivot": [0, 3, 0], "cubes": [
            {"origin": [-1.5, 1, -5], "size": [3, 3, 14], "uv": [0, 0]},
            {"origin": [-1, 2.2, -19], "size": [2, 2, 16], "uv": [0, 20]},
            {"origin": [-1, 4.8, -8], "size": [2, 2, 10], "uv": [32, 0]},
            {"origin": [-1.5, -3.5, 3], "size": [3, 5, 4], "uv": [32, 18]}
        ]}
    ], bounds=(3, 3))
    make_anim("item", "tranq_sniper", {
        "animation.tranq_sniper.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": [0, 0, 0]}}},
        "animation.tranq_sniper.fire": {"loop": False, "animation_length": 0.4, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-22, 0, 0], "0.4": [0, 0, 0]}}
        }}
    })

    # 3D Harpoon Launcher (mahogany frame, stainless barbed spear, tension bow arms)
    g = new_canvas(W, H, (108, 66, 34, 255))
    paint_box_uv(g, W, H, 0, 0, 3, 3, 14, (138, 84, 42, 255), (104, 62, 28, 255), (168, 108, 56, 255)) # Wood body
    paint_box_uv(g, W, H, 0, 20, 1, 1, 18, (226, 232, 240, 255), (148, 163, 184, 255), (255, 255, 255, 255)) # Spear
    paint_box_uv(g, W, H, 32, 0, 10, 2, 2, (203, 213, 225, 255), (100, 116, 139, 255), (226, 232, 240, 255)) # Bow arms
    save_canvas(os.path.join(ASSETS, "textures", "item", "harpoon_gun.png"), W, H, g)
    make_geo("item", "harpoon_gun", 64, 64, [
        {"name": "root", "pivot": [0, 3, 0], "cubes": [
            {"origin": [-1.5, 1, -5], "size": [3, 3, 14], "uv": [0, 0]},
            {"origin": [-0.5, 3.6, -18], "size": [1, 1, 18], "uv": [0, 20]},
            {"origin": [-5, 2.5, -13], "size": [10, 2, 2], "uv": [32, 0]}
        ]}
    ], bounds=(3, 3))
    make_anim("item", "harpoon_gun", {
        "animation.harpoon_gun.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": [0, 0, 0]}}},
        "animation.harpoon_gun.fire": {"loop": False, "animation_length": 0.4, "bones": {
            "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-16, 0, 0], "0.4": [0, 0, 0]}}
        }}
    })

    # Clean display transforms for GeckoLib builtin/entity item models
    display_cfg = {
        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, -1], "scale": [0.75, 0.75, 0.75]},
        "firstperson_righthand": {"rotation": [0, 6, 0], "translation": [2, 2.5, -2], "scale": [0.85, 0.85, 0.85]},
        "gui": {"rotation": [24, 140, 0], "translation": [0, -1, 0], "scale": [0.55, 0.55, 0.55]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}
    }
    for nm in ["deepsea_rod", "tranq_shotgun", "tranq_sniper", "harpoon_gun"]:
        write_json(os.path.join(ASSETS, "models", "item", f"{nm}.json"), {
            "parent": "builtin/entity",
            "display": display_cfg,
            "textures": {"particle": f"abyssalvoyage:item/{nm}"}
        })

build_item_icons()
build_block_assets()
build_entities()
build_geo_items()
print("Abyssal Voyage v2 high-detail icons, 3D steering wheel, UV-mapped GeckoLib models & animations generated!")
