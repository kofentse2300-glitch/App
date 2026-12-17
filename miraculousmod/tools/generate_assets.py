#!/usr/bin/env python3
"""Procedural pixel-art texture, 3D GeckoLib model, animation, recipe & lang generator
for Miraculous: Kwami Awakening (Minecraft 1.20.1 Forge). Pure Python stdlib."""

import json, math, os, struct, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src" / "main" / "resources"
ASSETS = RES / "assets" / "miraculousmod"
DATA = RES / "data" / "miraculousmod"

def write_png(path: Path, w: int, h: int, pixels):
    """pixels: flat list/bytearray of length w*h*4 RGBA (row-major, top-to-bottom)."""
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = bytearray()
    stride = w * 4
    for y in range(h):
        raw.append(0)
        raw.extend(pixels[y * stride:(y + 1) * stride])
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xffffffff)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    path.write_bytes(png)

def write_json(path: Path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")

def clamp(v, lo=0, hi=255):
    return lo if v < lo else (hi if v > hi else int(round(v)))

def hex_rgb(s):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16))

def shade(rgb, factor, tint=None):
    r, g, b = rgb
    if tint is not None and factor < 1.0:
        t = min(1.0, (1.0 - factor) * 0.45)
        r = r * (1 - t) + tint[0] * t
        g = g * (1 - t) + tint[1] * t
        b = b * (1 - t) + tint[2] * t
    return (clamp(r * factor), clamp(g * factor), clamp(b * factor))

def blend(c1, c2, t):
    return (clamp(c1[0]*(1-t)+c2[0]*t), clamp(c1[1]*(1-t)+c2[1]*t), clamp(c1[2]*(1-t)+c2[2]*t))

class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.buf = bytearray(w * h * 4)
        self.glow = bytearray(w * h * 4)

    def put(self, x, y, rgb, a=255, glow=None, glow_a=255):
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            if a == 0:
                self.buf[i:i+4] = b'\x00\x00\x00\x00'
                self.glow[i:i+4] = b'\x00\x00\x00\x00'
            elif a == 255 or self.buf[i+3] == 0:
                self.buf[i:i+4] = bytes((rgb[0], rgb[1], rgb[2], a))
            else:
                sa = a / 255.0
                da = self.buf[i+3] / 255.0
                oa = sa + da * (1 - sa)
                if oa > 0:
                    for c in range(3):
                        self.buf[i+c] = clamp((rgb[c]*sa + self.buf[i+c]*da*(1-sa))/oa)
                    self.buf[i+3] = clamp(oa * 255)
            if glow is not None:
                self.glow[i:i+4] = bytes((glow[0], glow[1], glow[2], glow_a))

    def fill_rect(self, x0, y0, w, h, base, cool_shadow=(18, 16, 36), a=255, grain=0.05, border=True, glow=None):
        for dy in range(h):
            for dx in range(w):
                nx = dx / max(1, w - 1)
                ny = dy / max(1, h - 1)
                # Top-left directional light + subtle cylindrical curvature
                light = 1.14 - 0.24 * ny - 0.14 * abs(nx - 0.35)
                if border:
                    if dy == 0 or dx == 0:
                        light += 0.08
                    elif dy == h - 1 or dx == w - 1:
                        light -= 0.18
                # Deterministic micro-weave texture
                hsh = ((dx * 73 + dy * 139 + x0 * 17 + y0 * 31) & 15) / 15.0 - 0.5
                light += hsh * grain
                self.put(x0 + dx, y0 + dy, shade(base, light, cool_shadow), a=a, glow=glow)

    def disc(self, cx, cy, r, col, a=255, glow=None, shade_disc=False):
        for y in range(int(math.floor(cy - r)), int(math.ceil(cy + r)) + 1):
            for x in range(int(math.floor(cx - r)), int(math.ceil(cx + r)) + 1):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    c = col
                    if shade_disc and r > 0:
                        nx = (x - cx) / r
                        ny = (y - cy) / r
                        c = shade(col, 1.18 - 0.32 * (nx * 0.5 + ny * 0.8))
                    self.put(x, y, c, a=a, glow=glow)

    def hline(self, x0, x1, y, col, a=255, glow=None):
        for x in range(x0, x1 + 1):
            self.put(x, y, col, a=a, glow=glow)

    def vline(self, x, y0, y1, col, a=255, glow=None):
        for y in range(y0, y1 + 1):
            self.put(x, y, col, a=a, glow=glow)

    def box_uv(self, u, v, sx, sy, sz, base, trim=None, a=255, grain=0.06, glow=None):
        """Paint all 6 faces of a Bedrock box-UV cuboid of size (sx, sy, sz)."""
        # top (u+sz, v, sx, sz), bottom (u+sz+sx, v, sx, sz)
        # right (u, v+sz, sz, sy), front (u+sz, v+sz, sx, sy), left (u+sz+sx, v+sz, sz, sy), back (u+sz+sx+sz, v+sz, sx, sy)
        self.fill_rect(u + sz, v, sx, sz, shade(base, 1.12), a=a, grain=grain)
        self.fill_rect(u + sz + sx, v, sx, sz, shade(base, 0.72), a=a, grain=grain)
        self.fill_rect(u, v + sz, sz, sy, shade(base, 0.90), a=a, grain=grain)
        self.fill_rect(u + sz, v + sz, sx, sy, shade(base, 1.05), a=a, grain=grain, glow=glow)
        self.fill_rect(u + sz + sx, v + sz, sz, sy, shade(base, 0.88), a=a, grain=grain)
        self.fill_rect(u + sz + sx + sz, v + sz, sx, sy, shade(base, 0.95), a=a, grain=grain)
        if trim is not None:
            self.hline(u, u + 2*(sx+sz) - 1, v + sz, trim, a=a)
            self.hline(u, u + 2*(sx+sz) - 1, v + sz + sy - 1, shade(trim, 0.75), a=a)

    def outline_16(self, dark):
        out = bytearray(self.buf)
        for y in range(self.h):
            for x in range(self.w):
                if self.buf[(y*self.w+x)*4 + 3] == 0:
                    neigh = False
                    for ox, oy in ((-1,0),(1,0),(0,-1),(0,1)):
                        nx, ny = x+ox, y+oy
                        if 0 <= nx < self.w and 0 <= ny < self.h:
                            if self.buf[(ny*self.w+nx)*4 + 3] > 200:
                                neigh = True
                                break
                    if neigh:
                        i = (y*self.w+x)*4
                        out[i:i+4] = bytes((dark[0], dark[1], dark[2], 255))
        self.buf = out

    def save(self, path: Path, save_glow=False):
        write_png(path, self.w, self.h, self.buf)
        if save_glow:
            gpath = path.with_name(path.stem + "_glowmask.png")
            write_png(gpath, self.w, self.h, self.glow)

HEROES = {
    "ladybug": {
        "name": "Ladybug",
        "jewel": "Ladybug Earrings",
        "weapon": "Ladybug Yo-Yo",
        "primary": hex_rgb("#D91636"),
        "secondary": hex_rgb("#16151D"),
        "accent": hex_rgb("#FF4D79"),
        "glow": hex_rgb("#FF2E63"),
        "trim": hex_rgb("#261822"),
        "hair": hex_rgb("#132247"),
        "eye": hex_rgb("#38B6FF"),
        "metal": hex_rgb("#F4D03F"),
    },
    "cat": {
        "name": "Cat Noir",
        "jewel": "Cat Ring",
        "weapon": "Cat Noir Baton",
        "primary": hex_rgb("#1A1C24"),
        "secondary": hex_rgb("#2D3240"),
        "accent": hex_rgb("#F2C94C"),
        "glow": hex_rgb("#39FF7A"),
        "trim": hex_rgb("#B8C4D4"),
        "hair": hex_rgb("#F5D76E"),
        "eye": hex_rgb("#39FF7A"),
        "metal": hex_rgb("#D8E2EC"),
    },
    "fox": {
        "name": "Rena Rouge",
        "jewel": "Fox Necklace",
        "weapon": "Rena Rouge Flute",
        "primary": hex_rgb("#E86A17"),
        "secondary": hex_rgb("#F7F3EC"),
        "accent": hex_rgb("#1F1C24"),
        "glow": hex_rgb("#FFAE33"),
        "trim": hex_rgb("#FFB84D"),
        "hair": hex_rgb("#5E2B14"),
        "eye": hex_rgb("#FF9F1C"),
        "metal": hex_rgb("#F4B942"),
    },
    "turtle": {
        "name": "Carapace",
        "jewel": "Turtle Bracelet",
        "weapon": "Carapace Shield",
        "primary": hex_rgb("#247A46"),
        "secondary": hex_rgb("#7FB04A"),
        "accent": hex_rgb("#173B28"),
        "glow": hex_rgb("#4CFFA0"),
        "trim": hex_rgb("#A6E26B"),
        "hair": hex_rgb("#2C1D14"),
        "eye": hex_rgb("#FFC857"),
        "metal": hex_rgb("#48C774"),
    },
    "bee": {
        "name": "Queen Bee",
        "jewel": "Bee Comb",
        "weapon": "Bee Spinning Top",
        "primary": hex_rgb("#F2B705"),
        "secondary": hex_rgb("#18161C"),
        "accent": hex_rgb("#FFF0A6"),
        "glow": hex_rgb("#FFE14D"),
        "trim": hex_rgb("#FFD23F"),
        "hair": hex_rgb("#F7DC6F"),
        "eye": hex_rgb("#5BC0EB"),
        "metal": hex_rgb("#FFE066"),
    },
    "butterfly": {
        "name": "Hawk Moth",
        "jewel": "Butterfly Brooch",
        "weapon": "Hawk Moth Cane",
        "primary": hex_rgb("#4B286D"),
        "secondary": hex_rgb("#262230"),
        "accent": hex_rgb("#C9C3D9"),
        "glow": hex_rgb("#C96BFF"),
        "trim": hex_rgb("#E5E0F5"),
        "hair": hex_rgb("#D9D4E6"),
        "eye": hex_rgb("#B565FF"),
        "metal": hex_rgb("#DCD6EB"),
    },
    "peacock": {
        "name": "Mayura",
        "jewel": "Peacock Brooch",
        "weapon": "Peacock Fan",
        "primary": hex_rgb("#1B3B8C"),
        "secondary": hex_rgb("#0E1D47"),
        "accent": hex_rgb("#1CCAD8"),
        "glow": hex_rgb("#FF4FD8"),
        "trim": hex_rgb("#2CE6D6"),
        "hair": hex_rgb("#132A63"),
        "eye": hex_rgb("#FF55A3"),
        "metal": hex_rgb("#3AD1E8"),
    },
    "dragon": {
        "name": "Ryuko",
        "jewel": "Dragon Choker",
        "weapon": "Dragon Sword",
        "primary": hex_rgb("#B81424"),
        "secondary": hex_rgb("#1A171C"),
        "accent": hex_rgb("#F2B830"),
        "glow": hex_rgb("#FFCF40"),
        "trim": hex_rgb("#FFD15C"),
        "hair": hex_rgb("#172038"),
        "eye": hex_rgb("#FF5A36"),
        "metal": hex_rgb("#F5C451"),
    },
}

# ---------------------------------------------------------------------------
# 1. 3D GECKOLIB SUIT GEOMETRY + TEXTURE + ANIMATION (128x64 texture sheet)
# ---------------------------------------------------------------------------
def build_suit_geo(hid: str):
    """Creates a GeckoLib 4.4 armor .geo.json (format 1.12.0) with unique 3D silhouette accessories."""
    bones = []

    head_cubes = [
        # Fitted superhero mask + hood crown layer
        {"origin": [-4, 24, -4], "size": [8, 8, 8], "inflate": 0.45, "uv": [0, 0]},
        # Sculpted face mask crest
        {"origin": [-4, 26.5, -4.65], "size": [8, 3, 1], "inflate": 0.05, "uv": [64, 0]},
    ]
    head_children = []

    body_cubes = [
        {"origin": [-4, 12, -2], "size": [8, 12, 4], "inflate": 0.35, "uv": [16, 16]},
        # Sculpted belt / emblem trim
        {"origin": [-4.2, 12, -2.35], "size": [8.4, 2, 4.7], "inflate": 0.1, "uv": [64, 8]},
    ]
    body_children = []

    if hid == "ladybug":
        # Sculpted flowing twin pigtails + glowing crimson ribbons
        head_children.append({
            "name": "pigtail_left", "parent": "armorHead", "pivot": [4.3, 27.5, 2.2],
            "rotation": [12, 0, -22],
            "cubes": [
                {"origin": [3.5, 21.5, 1.5], "size": [2, 6, 2], "uv": [64, 20]},
                {"origin": [3.8, 18.0, 2.0], "size": [1.5, 4, 1.2], "uv": [74, 20]},
                {"origin": [3.2, 26.8, 1.0], "size": [2.6, 1.6, 2.8], "uv": [84, 20]},
            ]
        })
        head_children.append({
            "name": "pigtail_right", "parent": "armorHead", "pivot": [-4.3, 27.5, 2.2],
            "rotation": [12, 0, 22],
            "cubes": [
                {"origin": [-5.5, 21.5, 1.5], "size": [2, 6, 2], "uv": [64, 20]},
                {"origin": [-5.3, 18.0, 2.0], "size": [1.5, 4, 1.2], "uv": [74, 20]},
                {"origin": [-5.8, 26.8, 1.0], "size": [2.6, 1.6, 2.8], "uv": [84, 20]},
            ]
        })
        # Hip yo-yo holster disc
        body_cubes.append({"origin": [3.6, 12.2, -1.5], "size": [1.5, 3, 3], "uv": [84, 28]})
        # High collar
        body_cubes.append({"origin": [-3, 23.2, -2.5], "size": [6, 1.6, 5], "uv": [96, 0]})

    elif hid == "cat":
        # Pointed 3D cat ears
        head_children.append({
            "name": "ear_left", "parent": "armorHead", "pivot": [2.8, 32.0, 0.0],
            "rotation": [6, 0, 14],
            "cubes": [
                {"origin": [1.8, 31.8, -1.0], "size": [2.2, 3.2, 1.8], "uv": [64, 20]},
                {"origin": [2.2, 34.8, -0.7], "size": [1.4, 1.4, 1.2], "uv": [74, 20]},
            ]
        })
        head_children.append({
            "name": "ear_right", "parent": "armorHead", "pivot": [-2.8, 32.0, 0.0],
            "rotation": [6, 0, -14],
            "cubes": [
                {"origin": [-4.0, 31.8, -1.0], "size": [2.2, 3.2, 1.8], "uv": [64, 20]},
                {"origin": [-3.6, 34.8, -0.7], "size": [1.4, 1.4, 1.2], "uv": [74, 20]},
            ]
        })
        # Golden cat bell at collar
        body_cubes.append({"origin": [-1.2, 21.8, -3.4], "size": [2.4, 2.4, 1.8], "uv": [84, 20]})
        # 3-segment animated belt-tail
        body_children.append({
            "name": "tail_1", "parent": "armorBody", "pivot": [0, 13.0, 2.4],
            "rotation": [-32, 0, 0],
            "cubes": [{"origin": [-0.8, 12.2, 2.4], "size": [1.6, 1.6, 6], "uv": [64, 30]}]
        })
        body_children.append({
            "name": "tail_2", "parent": "tail_1", "pivot": [0, 13.0, 8.2],
            "rotation": [18, 0, 0],
            "cubes": [{"origin": [-0.7, 12.3, 8.2], "size": [1.4, 1.4, 6], "uv": [80, 30]}]
        })
        body_children.append({
            "name": "tail_3", "parent": "tail_2", "pivot": [0, 13.0, 14.0],
            "rotation": [28, 0, 0],
            "cubes": [{"origin": [-0.6, 12.4, 14.0], "size": [1.2, 1.2, 5], "uv": [96, 30]}]
        })

    elif hid == "fox":
        # Tall pointed fox ears with cream tips
        head_children.append({
            "name": "ear_left", "parent": "armorHead", "pivot": [3.0, 32.0, -0.2],
            "rotation": [8, -10, 18],
            "cubes": [
                {"origin": [1.8, 31.8, -1.2], "size": [2.6, 4.2, 1.8], "uv": [64, 20]},
                {"origin": [2.3, 35.8, -0.9], "size": [1.6, 1.8, 1.2], "uv": [74, 20]},
            ]
        })
        head_children.append({
            "name": "ear_right", "parent": "armorHead", "pivot": [-3.0, 32.0, -0.2],
            "rotation": [8, 10, -18],
            "cubes": [
                {"origin": [-4.4, 31.8, -1.2], "size": [2.6, 4.2, 1.8], "uv": [64, 20]},
                {"origin": [-3.9, 35.8, -0.9], "size": [1.6, 1.8, 1.2], "uv": [74, 20]},
            ]
        })
        # Fox pendant charm
        body_cubes.append({"origin": [-1.2, 21.0, -3.1], "size": [2.4, 2.6, 1.0], "uv": [84, 20]})
        # Fluffy white-tipped 2-segment fox tail
        body_children.append({
            "name": "tail_1", "parent": "armorBody", "pivot": [0, 13.0, 2.4],
            "rotation": [-24, 0, 0],
            "cubes": [{"origin": [-2.2, 11.2, 2.2], "size": [4.4, 3.8, 6.5], "uv": [64, 30]}]
        })
        body_children.append({
            "name": "tail_2", "parent": "tail_1", "pivot": [0, 13.0, 8.4],
            "rotation": [22, 0, 0],
            "cubes": [{"origin": [-1.6, 11.6, 8.4], "size": [3.2, 3.0, 5.2], "uv": [88, 30]}]
        })

    elif hid == "turtle":
        # Tactile glowing amber goggles visor + hood crest
        head_cubes.append({"origin": [-4.3, 27.0, -5.1], "size": [3.6, 2.6, 1.5], "uv": [64, 20]})
        head_cubes.append({"origin": [0.7, 27.0, -5.1], "size": [3.6, 2.6, 1.5], "uv": [64, 20]})
        head_cubes.append({"origin": [-4.5, 29.8, -4.4], "size": [9.0, 3.0, 9.0], "uv": [90, 0]})
        # Raised hexagonal 3D turtle carapace backpack
        body_children.append({
            "name": "shell_pack", "parent": "armorBody", "pivot": [0, 18.0, 2.5],
            "cubes": [
                {"origin": [-4.6, 13.0, 2.3], "size": [9.2, 10.2, 3.0], "uv": [64, 28]},
                {"origin": [-3.4, 14.4, 4.8], "size": [6.8, 7.4, 1.6], "uv": [90, 28]},
                {"origin": [-2.0, 16.0, 6.0], "size": [4.0, 4.2, 0.9], "uv": [108, 28]},
            ]
        })

    elif hid == "bee":
        # Sculpted golden hair-comb crown + sleek bun
        head_cubes.append({"origin": [-3.2, 32.0, -3.0], "size": [6.4, 2.4, 2.0], "uv": [84, 20]})
        head_cubes.append({"origin": [-2.2, 29.0, 4.0], "size": [4.4, 4.4, 3.2], "uv": [64, 20]})
        # Articulated translucent golden-iridescent bee wings
        body_children.append({
            "name": "wing_left", "parent": "armorBody", "pivot": [1.8, 21.0, 2.6],
            "rotation": [12, -32, -16],
            "cubes": [
                {"origin": [1.8, 17.5, 2.6], "size": [9.5, 5.5, 0.6], "uv": [64, 32]},
                {"origin": [2.2, 13.8, 2.7], "size": [6.5, 3.8, 0.5], "uv": [64, 42]},
            ]
        })
        body_children.append({
            "name": "wing_right", "parent": "armorBody", "pivot": [-1.8, 21.0, 2.6],
            "rotation": [12, 32, 16],
            "cubes": [
                {"origin": [-11.3, 17.5, 2.6], "size": [9.5, 5.5, 0.6], "uv": [64, 32]},
                {"origin": [-8.7, 13.8, 2.7], "size": [6.5, 3.8, 0.5], "uv": [64, 42]},
            ]
        })

    elif hid == "butterfly":
        # Sleek sculpted silver-lavender visor helmet
        head_cubes.append({"origin": [-4.4, 24.4, -4.4], "size": [8.8, 8.2, 8.8], "inflate": 0.12, "uv": [90, 0]})
        # Glowing butterfly brooch cravat
        body_cubes.append({"origin": [-1.6, 21.2, -3.1], "size": [3.2, 2.4, 1.0], "uv": [84, 20]})
        # Dramatic flared butterfly high collar lapels
        body_children.append({
            "name": "collar_left", "parent": "armorBody", "pivot": [3.2, 23.2, 0.0],
            "rotation": [-12, 10, 26],
            "cubes": [{"origin": [2.8, 22.8, -2.4], "size": [1.4, 6.2, 5.2], "uv": [64, 20]}]
        })
        body_children.append({
            "name": "collar_right", "parent": "armorBody", "pivot": [-3.2, 23.2, 0.0],
            "rotation": [-12, -10, -26],
            "cubes": [{"origin": [-4.2, 22.8, -2.4], "size": [1.4, 6.2, 5.2], "uv": [64, 20]}]
        })
        # Sweeping aristocratic coattails
        body_children.append({
            "name": "coattail_back", "parent": "armorBody", "pivot": [0, 12.8, 2.3],
            "rotation": [14, 0, 0],
            "cubes": [
                {"origin": [-4.4, 2.2, 2.0], "size": [4.0, 10.8, 0.9], "uv": [84, 30]},
                {"origin": [0.4, 2.2, 2.0], "size": [4.0, 10.8, 0.9], "uv": [96, 30]},
            ]
        })

    elif hid == "peacock":
        # Asymmetrical royal fascinator hat + curved plume
        head_cubes.append({"origin": [-3.8, 32.0, -3.8], "size": [8.6, 2.2, 7.6], "rotation": [0, 0, -10], "pivot": [0, 32.5, 0], "uv": [90, 0]})
        head_children.append({
            "name": "hat_plume", "parent": "armorHead", "pivot": [3.6, 33.8, -1.0],
            "rotation": [-24, 15, 22],
            "cubes": [{"origin": [3.0, 33.8, -1.4], "size": [1.2, 6.4, 2.8], "uv": [64, 20]}]
        })
        # Glowing peacock brooch
        body_cubes.append({"origin": [-1.8, 21.0, -3.1], "size": [3.6, 2.2, 1.0], "uv": [84, 20]})
        # 5 fanned iridescent peacock tail feathers
        for idx, ang in enumerate([-44, -22, 0, 22, 44]):
            body_children.append({
                "name": f"feather_{idx}", "parent": "armorBody", "pivot": [0, 14.0, 2.5],
                "rotation": [26 + abs(ang)*0.12, 0, ang],
                "cubes": [
                    {"origin": [-1.1, 14.0, 2.4], "size": [2.2, 13.5, 0.6], "uv": [64, 34]},
                    {"origin": [-1.8, 25.0, 2.2], "size": [3.6, 4.0, 0.9], "uv": [84, 34]},
                ]
            })

    elif hid == "dragon":
        # Curved golden dragon horns + crown circlet
        head_children.append({
            "name": "horn_left", "parent": "armorHead", "pivot": [2.8, 31.8, -1.2],
            "rotation": [-34, 18, 22],
            "cubes": [
                {"origin": [2.0, 31.6, -2.0], "size": [1.6, 4.6, 1.6], "uv": [84, 20]},
                {"origin": [2.3, 36.0, -1.7], "size": [1.0, 2.8, 1.0], "uv": [92, 20]},
            ]
        })
        head_children.append({
            "name": "horn_right", "parent": "armorHead", "pivot": [-2.8, 31.8, -1.2],
            "rotation": [-34, -18, -22],
            "cubes": [
                {"origin": [-3.6, 31.6, -2.0], "size": [1.6, 4.6, 1.6], "uv": [84, 20]},
                {"origin": [-3.3, 36.0, -1.7], "size": [1.0, 2.8, 1.0], "uv": [92, 20]},
            ]
        })
        # Glowing dragon choker orb + shoulder pauldrons
        body_cubes.append({"origin": [-1.3, 22.0, -3.0], "size": [2.6, 2.2, 1.0], "uv": [84, 20]})
        # Flowing warrior twin sash ribbons
        body_children.append({
            "name": "sash_left", "parent": "armorBody", "pivot": [2.4, 13.0, 2.4],
            "rotation": [22, -10, -14],
            "cubes": [{"origin": [1.4, 1.0, 2.2], "size": [2.0, 12.2, 0.6], "uv": [64, 32]}]
        })
        body_children.append({
            "name": "sash_right", "parent": "armorBody", "pivot": [-2.4, 13.0, 2.4],
            "rotation": [22, 10, 14],
            "cubes": [{"origin": [-3.4, 1.0, 2.2], "size": [2.0, 12.2, 0.6], "uv": [64, 32]}]
        })

    bones.append({"name": "armorHead", "pivot": [0, 24, 0], "cubes": head_cubes})
    bones.extend(head_children)
    bones.append({"name": "armorBody", "pivot": [0, 24, 0], "cubes": body_cubes})
    bones.extend(body_children)

    # Arms, Legs, Boots (exact GeckoLib 4 GeoArmorRenderer bones)
    bones.append({
        "name": "armorRightArm", "pivot": [-5, 22, 0],
        "cubes": [
            {"origin": [-8, 12, -2], "size": [4, 12, 4], "inflate": 0.35, "uv": [40, 16]},
            {"origin": [-8.3, 13.2, -2.3], "size": [4.6, 2.2, 4.6], "uv": [96, 18]},
        ]
    })
    bones.append({
        "name": "armorLeftArm", "pivot": [5, 22, 0],
        "cubes": [
            {"origin": [4, 12, -2], "size": [4, 12, 4], "inflate": 0.35, "mirror": True, "uv": [40, 16]},
            {"origin": [3.7, 13.2, -2.3], "size": [4.6, 2.2, 4.6], "uv": [96, 18]},
        ]
    })
    bones.append({
        "name": "armorRightLeg", "pivot": [-1.9, 12, 0],
        "cubes": [{"origin": [-3.9, 0, -2], "size": [4, 12, 4], "inflate": 0.25, "uv": [0, 16]}]
    })
    bones.append({
        "name": "armorLeftLeg", "pivot": [1.9, 12, 0],
        "cubes": [{"origin": [-0.1, 0, -2], "size": [4, 12, 4], "inflate": 0.25, "mirror": True, "uv": [0, 16]}]
    })
    bones.append({
        "name": "armorRightBoot", "pivot": [-1.9, 12, 0],
        "cubes": [{"origin": [-3.9, 0, -2], "size": [4, 5, 4], "inflate": 0.48, "uv": [0, 36]}]
    })
    bones.append({
        "name": "armorLeftBoot", "pivot": [1.9, 12, 0],
        "cubes": [{"origin": [-0.1, 0, -2], "size": [4, 5, 4], "inflate": 0.48, "mirror": True, "uv": [0, 36]}]
    })

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.suit_{hid}",
                "texture_width": 128,
                "texture_height": 64,
                "visible_bounds_width": 3,
                "visible_bounds_height": 3.5,
                "visible_bounds_offset": [0, 1.4, 0]
            },
            "bones": bones
        }]
    }

def build_suit_texture(hid: str, h):
    c = Canvas(128, 64)
    p, s, a, g, t = h["primary"], h["secondary"], h["accent"], h["glow"], h["trim"]
    hair, eye, metal = h["hair"], h["eye"], h["metal"]

    # Base head / hood
    c.box_uv(0, 0, 8, 8, 8, hair if hid in ("ladybug", "fox", "bee", "peacock", "dragon") else p, grain=0.07)
    # Face front (8..15, 8..15) subtle skin-tone masked opening for organic look, or full visor
    if hid == "butterfly":
        c.fill_rect(8, 8, 8, 8, a, grain=0.04)
    else:
        c.fill_rect(8, 8, 8, 8, (232, 198, 174) if hid not in ("fox", "turtle") else (168, 114, 78), grain=0.03)
    # Sculpted mask band across eyes
    mask_col = p if hid in ("ladybug", "fox", "turtle", "bee", "dragon") else (s if hid == "cat" else a)
    c.fill_rect(8, 10, 8, 3, mask_col, grain=0.04)
    c.box_uv(64, 0, 8, 3, 1, mask_col, trim=shade(mask_col, 0.7))
    # Glowing eyes
    for ex in (9, 10, 13, 14):
        c.put(ex, 11, eye, glow=eye)
    c.put(9, 11, blend(eye, (255,255,255), 0.45), glow=(255,255,255))
    c.put(13, 11, blend(eye, (255,255,255), 0.45), glow=(255,255,255))

    # Torso, arms, legs, boots
    c.box_uv(16, 16, 8, 12, 4, p, trim=t, grain=0.08)
    c.box_uv(40, 16, 4, 12, 4, p, trim=t, grain=0.08)
    c.box_uv(0, 16, 4, 12, 4, p, trim=t, grain=0.08)
    c.box_uv(0, 36, 4, 5, 4, s, trim=t, grain=0.06)

    # Belt & cuffs
    c.box_uv(64, 8, 8, 2, 4, s, trim=t)
    c.fill_rect(70, 12, 4, 2, metal, glow=g if hid in ("cat","bee","dragon") else None)
    c.box_uv(96, 18, 4, 2, 4, s, trim=t)
    # Glowing cuff accent strips
    c.hline(100, 103, 22, g, glow=g)

    # Signature hero patterns!
    if hid == "ladybug":
        # Crisp polka dots across torso, arms, legs, mask!
        for dx, dy in [(21,21),(25,22),(22,26),(26,27),(34,22),(37,26),(18,24),(45,22),(46,27),(5,22),(6,27),(13,24)]:
            c.disc(dx, dy, 0.9, s)
        for dx, dy in [(66,2),(69,1),(72,2)]:
            c.put(dx, dy, s)
        # Pigtails & red ribbons
        c.box_uv(64, 20, 2, 6, 2, hair)
        c.box_uv(74, 20, 1, 4, 1, shade(hair, 0.85))
        c.box_uv(84, 20, 2, 1, 2, p, trim=a)
        c.box_uv(84, 28, 1, 3, 3, p, trim=s)
        c.put(87, 32, s)
        c.box_uv(96, 0, 6, 1, 5, s, trim=p)
    elif hid == "cat":
        # Sleek seam stitching + glowing zipper line + emerald bell sheen
        c.vline(23, 20, 31, metal)
        c.vline(24, 20, 31, s)
        c.put(23, 22, g, glow=g)
        c.box_uv(64, 20, 2, 3, 1, p, trim=s)
        c.put(66, 22, shade(a, 0.8))
        c.box_uv(74, 20, 1, 1, 1, s)
        c.box_uv(84, 20, 2, 2, 1, a, trim=shade(a, 1.2))
        c.put(86, 22, g, glow=g)
        c.box_uv(64, 30, 1, 1, 6, p, trim=s)
        c.box_uv(80, 30, 1, 1, 6, p, trim=s)
        c.box_uv(96, 30, 1, 1, 5, s, trim=g)
        c.put(101, 35, g, glow=g)
        # Silver boot toe-caps & glove claws
        c.hline(4, 7, 44, metal)
        c.hline(44, 47, 31, metal, glow=g)
    elif hid == "fox":
        # Crisp white front chest & lower sleeves
        c.fill_rect(21, 21, 6, 9, s, grain=0.03)
        c.fill_rect(44, 26, 4, 5, a, grain=0.05)
        c.fill_rect(4, 26, 4, 5, a, grain=0.05)
        c.box_uv(64, 20, 2, 4, 1, p, trim=a)
        c.box_uv(74, 20, 1, 1, 1, s)
        c.box_uv(84, 20, 2, 2, 1, metal, trim=s)
        c.put(86, 22, g, glow=g)
        c.box_uv(64, 30, 4, 3, 6, p, trim=shade(p, 0.8))
        c.box_uv(88, 30, 3, 3, 5, s, trim=shade(s, 0.9))
    elif hid == "turtle":
        # Olive-green tactical chest chevron & dark hood
        c.fill_rect(21, 21, 6, 5, s, grain=0.05)
        c.hline(21, 26, 26, g, glow=g)
        c.box_uv(64, 20, 3, 2, 1, a, trim=metal)
        c.fill_rect(65, 21, 3, 2, eye, glow=eye)
        c.box_uv(90, 0, 9, 3, 9, p, trim=s)
        c.box_uv(64, 28, 9, 10, 3, a, trim=s)
        c.box_uv(90, 28, 6, 7, 1, p, trim=g)
        c.box_uv(108, 28, 4, 4, 1, s, trim=g)
        # Glowing hexagonal seam lines on shell
        for sy in (31, 34, 37):
            c.hline(91, 96, sy, g, glow=g)
        c.fill_rect(109, 30, 2, 2, g, glow=g)
    elif hid == "bee":
        # Bold horizontal jet-black bee stripes across torso, arms, legs!
        for sy in (21, 24, 27, 30):
            c.hline(20, 27, sy, s)
            c.hline(32, 39, sy, s)
            c.hline(44, 47, sy, s)
            c.hline(4, 7, sy, s)
        c.box_uv(64, 20, 4, 4, 3, hair, trim=p)
        c.box_uv(84, 20, 6, 2, 2, metal, trim=s)
        c.hline(86, 91, 22, g, glow=g)
        # Translucent shimmering golden bee wings
        c.box_uv(64, 32, 9, 5, 1, a, trim=p, a=185)
        c.box_uv(64, 42, 6, 3, 1, a, trim=p, a=175)
        for wx in range(66, 74, 2):
            c.vline(wx, 33, 37, g, a=210, glow=g)
    elif hid == "butterfly":
        # Tailored violet vest + silver cravat & glowing brooch
        c.fill_rect(22, 20, 4, 10, s)
        c.fill_rect(23, 20, 2, 5, t)
        c.put(23, 22, g, glow=g)
        c.put(24, 22, g, glow=g)
        c.box_uv(90, 0, 8, 8, 8, a, trim=t, grain=0.03)
        c.fill_rect(98, 10, 8, 3, p)
        c.put(99, 11, g, glow=g); c.put(104, 11, g, glow=g)
        c.box_uv(64, 20, 1, 6, 5, p, trim=g)
        c.box_uv(84, 20, 3, 2, 1, g, trim=t)
        c.box_uv(84, 30, 4, 10, 1, s, trim=p)
        c.box_uv(96, 30, 4, 10, 1, s, trim=p)
    elif hid == "peacock":
        # Deep indigo Victorian lapel + magenta collar + iridescent peacock eyes
        c.fill_rect(22, 20, 4, 8, s)
        c.hline(20, 27, 20, a)
        c.put(23, 22, g, glow=g); c.put(24, 22, a, glow=a)
        c.box_uv(90, 0, 8, 2, 7, s, trim=a)
        c.box_uv(64, 20, 1, 6, 2, a, trim=g)
        c.box_uv(84, 20, 3, 2, 1, a, trim=g)
        c.box_uv(64, 34, 2, 13, 1, p, trim=a)
        c.box_uv(84, 34, 3, 4, 1, a, trim=p)
        # Glowing magenta peacock eye spots on every tail feather!
        c.put(86, 36, g, glow=g); c.put(87, 36, g, glow=g)
        c.put(86, 37, (255,255,255), glow=(255,255,255))
    elif hid == "dragon":
        # Crisp obsidian & crimson Eastern wrap + gold dragon emblem
        c.fill_rect(20, 20, 8, 3, s)
        c.hline(20, 27, 23, a)
        for i in range(6):
            c.put(21 + i, 24 + i, s)
            if 22 + i <= 27:
                c.put(22 + i, 24 + i, a, glow=g)
        c.box_uv(84, 20, 1, 4, 1, a, trim=metal)
        c.box_uv(92, 20, 1, 2, 1, metal, glow=g)
        c.box_uv(64, 32, 2, 12, 1, p, trim=a)
        c.vline(66, 33, 44, g, glow=g)

    c.save(ASSETS / "textures" / "armor" / f"suit_{hid}.png", save_glow=True)

def build_suit_anim(hid: str):
    bones = {}
    if hid == "ladybug":
        bones["pigtail_left"] = {"rotation": {"0.0": [12, 0, -22], "0.8": [18, 8, -28], "1.6": [12, 0, -22]}}
        bones["pigtail_right"] = {"rotation": {"0.0": [12, 0, 22], "0.8": [18, -8, 28], "1.6": [12, 0, 22]}}
        length = 1.6
    elif hid == "cat":
        bones["tail_1"] = {"rotation": {"0.0": [-32, -16, 0], "0.9": [-28, 16, 0], "1.8": [-32, -16, 0]}}
        bones["tail_2"] = {"rotation": {"0.0": [18, 22, 0], "0.9": [24, -22, 0], "1.8": [18, 22, 0]}}
        bones["tail_3"] = {"rotation": {"0.0": [28, -28, 0], "0.9": [20, 28, 0], "1.8": [28, -28, 0]}}
        bones["ear_left"] = {"rotation": {"0.0": [6, 0, 14], "1.5": [6, 0, 14], "1.65": [14, 0, 24], "1.8": [6, 0, 14]}}
        length = 1.8
    elif hid == "fox":
        bones["tail_1"] = {"rotation": {"0.0": [-24, -12, 0], "0.7": [-18, 12, 0], "1.4": [-24, -12, 0]}}
        bones["tail_2"] = {"rotation": {"0.0": [22, 16, 0], "0.7": [28, -16, 0], "1.4": [22, 16, 0]}}
        bones["ear_right"] = {"rotation": {"0.0": [8, 10, -18], "0.7": [12, 14, -22], "1.4": [8, 10, -18]}}
        length = 1.4
    elif hid == "turtle":
        bones["shell_pack"] = {"scale": {"0.0": [1, 1, 1], "1.0": [1.02, 1.02, 1.04], "2.0": [1, 1, 1]}}
        length = 2.0
    elif hid == "bee":
        bones["wing_left"] = {"rotation": {"0.0": [12, -20, -10], "0.1": [12, -52, -24], "0.2": [12, -20, -10]}}
        bones["wing_right"] = {"rotation": {"0.0": [12, 20, 10], "0.1": [12, 52, 24], "0.2": [12, 20, 10]}}
        length = 0.2
    elif hid == "butterfly":
        bones["collar_left"] = {"rotation": {"0.0": [-12, 10, 26], "1.2": [-15, 16, 31], "2.4": [-12, 10, 26]}}
        bones["collar_right"] = {"rotation": {"0.0": [-12, -10, -26], "1.2": [-15, -16, -31], "2.4": [-12, -10, -26]}}
        bones["coattail_back"] = {"rotation": {"0.0": [14, 0, 0], "1.2": [22, 0, 0], "2.4": [14, 0, 0]}}
        length = 2.4
    elif hid == "peacock":
        for idx, ang in enumerate([-44, -22, 0, 22, 44]):
            shift = 4 if idx % 2 == 0 else -4
            bones[f"feather_{idx}"] = {"rotation": {"0.0": [26 + abs(ang)*0.12, 0, ang], "1.0": [32 + abs(ang)*0.12, 0, ang + shift], "2.0": [26 + abs(ang)*0.12, 0, ang]}}
        bones["hat_plume"] = {"rotation": {"0.0": [-24, 15, 22], "1.0": [-18, 22, 28], "2.0": [-24, 15, 22]}}
        length = 2.0
    else: # dragon
        bones["sash_left"] = {"rotation": {"0.0": [22, -10, -14], "0.6": [34, 8, -22], "1.2": [22, -10, -14]}}
        bones["sash_right"] = {"rotation": {"0.0": [22, 10, 14], "0.6": [34, -8, 22], "1.2": [22, 10, 14]}}
        length = 1.2
    return {
        "format_version": "1.8.0",
        "animations": {
            "idle": {"loop": True, "animation_length": length, "bones": bones}
        }
    }

# ---------------------------------------------------------------------------
# 2. 3D GECKOLIB WEAPON GEOMETRY + TEXTURE + ANIMATION (64x64)
# ---------------------------------------------------------------------------
def build_weapon(hid: str, h):
    c = Canvas(64, 64)
    p, s, a, g, m = h["primary"], h["secondary"], h["accent"], h["glow"], h["metal"]
    bones = []
    anims = {}

    if hid == "ladybug":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": []},
            {"name": "disc", "parent": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-4, 4, -2.2], "size": [8, 8, 1.4], "uv": [0, 0]},
                {"origin": [-4, 4, 0.8], "size": [8, 8, 1.4], "uv": [0, 0]},
                {"origin": [-2, 6, -1.0], "size": [4, 4, 2.0], "uv": [24, 0]},
            ]},
            {"name": "string_ring", "parent": "root", "pivot": [0, 12, 0], "cubes": [
                {"origin": [-0.5, 11.5, -0.5], "size": [1, 3.5, 1], "uv": [40, 0]}
            ]}
        ]
        c.box_uv(0, 0, 8, 8, 1, p, trim=s)
        for dx, dy in [(3,3),(7,3),(5,5),(3,7),(7,7)]:
            c.disc(dx, dy, 0.8, s)
        c.box_uv(24, 0, 4, 4, 2, a, trim=g)
        c.fill_rect(26, 2, 4, 4, g, glow=g)
        c.box_uv(40, 0, 1, 3, 1, (255, 220, 232), glow=g)
        anims = {
            "idle": {"loop": True, "animation_length": 1.6, "bones": {"disc": {"rotation": {"0.0": [0,0,0], "1.6": [0,0,360]}}}},
            "active": {"loop": True, "animation_length": 0.25, "bones": {"disc": {"rotation": {"0.0": [0,0,0], "0.25": [0,0,720]}}}}
        }
    elif hid == "cat":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-1.2, 2, -1.2], "size": [2.4, 12, 2.4], "uv": [0, 0]},
                {"origin": [-1.45, 7, -1.45], "size": [2.9, 2, 2.9], "uv": [16, 0]},
            ]},
            {"name": "top_seg", "parent": "root", "pivot": [0, 14, 0], "cubes": [
                {"origin": [-1.0, 14, -1.0], "size": [2.0, 11, 2.0], "uv": [0, 18]},
            ]},
            {"name": "bot_seg", "parent": "root", "pivot": [0, 2, 0], "cubes": [
                {"origin": [-1.0, -9, -1.0], "size": [2.0, 11, 2.0], "uv": [12, 18]},
            ]},
        ]
        c.box_uv(0, 0, 2, 12, 2, m, trim=p)
        c.box_uv(16, 0, 3, 2, 3, p, trim=g)
        c.fill_rect(19, 3, 3, 2, g, glow=g)
        c.box_uv(0, 18, 2, 11, 2, shade(m, 0.85), trim=p)
        c.box_uv(12, 18, 2, 11, 2, shade(m, 0.85), trim=p)
        anims = {
            "idle": {"loop": True, "animation_length": 2.0, "bones": {"top_seg": {"position": [0,0,0]}, "bot_seg": {"position": [0,0,0]}}},
            "active": {"loop": True, "animation_length": 0.4, "bones": {
                "top_seg": {"position": {"0.0": [0,0,0], "0.15": [0,7,0], "0.4": [0,0,0]}},
                "bot_seg": {"position": {"0.0": [0,0,0], "0.15": [0,-7,0], "0.4": [0,0,0]}},
                "root": {"rotation": {"0.0": [0,0,0], "0.4": [360,0,0]}}
            }}
        }
    elif hid == "fox":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-1.0, -4, -1.0], "size": [2.0, 24, 2.0], "uv": [0, 0]},
                {"origin": [-1.3, 18, -1.3], "size": [2.6, 2.5, 2.6], "uv": [14, 0]},
            ]},
            {"name": "tassel", "parent": "root", "pivot": [0, -4, 0], "cubes": [
                {"origin": [-1.1, -8, -1.1], "size": [2.2, 4, 2.2], "uv": [14, 10]},
            ]}
        ]
        c.box_uv(0, 0, 2, 24, 2, p, trim=s)
        for fy in (4, 8, 12, 16, 20):
            c.hline(0, 7, fy, a if fy % 8 == 0 else g, glow=g if fy % 8 != 0 else None)
        c.box_uv(14, 0, 2, 2, 2, s, trim=g)
        c.box_uv(14, 10, 2, 4, 2, s, trim=p)
        anims = {
            "idle": {"loop": True, "animation_length": 1.6, "bones": {"tassel": {"rotation": {"0.0": [0,0,-12], "0.8": [0,0,12], "1.6": [0,0,-12]}}}},
            "active": {"loop": True, "animation_length": 0.4, "bones": {"root": {"rotation": {"0.0": [0,0,0], "0.4": [0,360,0]}}}}
        }
    elif hid == "turtle":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-6.5, 1.5, -1.2], "size": [13, 13, 1.8], "uv": [0, 0]},
                {"origin": [-4.5, 3.5, -2.2], "size": [9, 9, 1.2], "uv": [0, 20]},
                {"origin": [-2.2, 5.8, -2.9], "size": [4.4, 4.4, 0.9], "uv": [26, 20]},
                {"origin": [-1.2, 6.0, 0.6], "size": [2.4, 4.0, 1.8], "uv": [40, 20]},
            ]}
        ]
        c.box_uv(0, 0, 13, 13, 2, a, trim=s)
        c.box_uv(0, 20, 9, 9, 1, p, trim=g)
        c.box_uv(26, 20, 4, 4, 1, s, trim=g)
        c.fill_rect(27, 21, 4, 4, g, glow=g)
        c.box_uv(40, 20, 2, 4, 2, (40, 45, 42))
        anims = {
            "idle": {"loop": True, "animation_length": 2.0, "bones": {"root": {"scale": {"0.0": [1,1,1], "1.0": [1.03,1.03,1.03], "2.0": [1,1,1]}}}},
            "active": {"loop": True, "animation_length": 0.35, "bones": {"root": {"rotation": {"0.0": [0,0,0], "0.35": [0,0,360]}}}}
        }
    elif hid == "bee":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": []},
            {"name": "top", "parent": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-3.6, 8, -3.6], "size": [7.2, 3.2, 7.2], "uv": [0, 0]},
                {"origin": [-2.4, 5, -2.4], "size": [4.8, 3.0, 4.8], "uv": [0, 14]},
                {"origin": [-1.0, 1.5, -1.0], "size": [2.0, 3.5, 2.0], "uv": [24, 14]},
                {"origin": [-1.2, 11.2, -1.2], "size": [2.4, 2.6, 2.4], "uv": [36, 14]},
            ]}
        ]
        c.box_uv(0, 0, 7, 3, 7, p, trim=s)
        c.box_uv(0, 14, 5, 3, 5, s, trim=p)
        c.box_uv(24, 14, 2, 3, 2, g, trim=a)
        c.fill_rect(26, 16, 2, 3, g, glow=g)
        c.box_uv(36, 14, 2, 2, 2, m, trim=g)
        anims = {
            "idle": {"loop": True, "animation_length": 0.9, "bones": {"top": {"rotation": {"0.0": [0,0,0], "0.9": [0,360,0]}}}},
            "active": {"loop": True, "animation_length": 0.18, "bones": {"top": {"rotation": {"0.0": [0,0,0], "0.18": [0,720,0]}}}}
        }
    elif hid == "butterfly":
        bones = [
            {"name": "root", "pivot": [0, 8, 0], "cubes": [
                {"origin": [-0.9, -12, -0.9], "size": [1.8, 28, 1.8], "uv": [0, 0]},
                {"origin": [-2.2, 16, -1.6], "size": [4.4, 3.2, 3.2], "uv": [14, 0]},
            ]},
            {"name": "rapier_blade", "parent": "root", "pivot": [0, 16, 0], "cubes": [
                {"origin": [-0.45, 16, -0.9], "size": [0.9, 14, 1.8], "uv": [14, 10]},
            ]}
        ]
        c.box_uv(0, 0, 2, 28, 2, s, trim=m)
        c.box_uv(14, 0, 4, 3, 3, m, trim=g)
        c.fill_rect(17, 3, 4, 3, g, glow=g)
        c.box_uv(14, 10, 1, 14, 2, g, trim=a)
        c.fill_rect(15, 12, 2, 14, g, glow=g)
        anims = {
            "idle": {"loop": True, "animation_length": 2.0, "bones": {"rapier_blade": {"scale": [0.1, 0.05, 0.1]}}},
            "active": {"loop": True, "animation_length": 0.5, "bones": {"rapier_blade": {"scale": [1.0, 1.0, 1.0]}}}
        }
    elif hid == "peacock":
        bones = [{"name": "root", "pivot": [0, 4, 0], "cubes": [
            {"origin": [-1.2, 1, -0.8], "size": [2.4, 3.5, 1.6], "uv": [0, 0]},
        ]}]
        idle_b, act_b = {}, {}
        for i, ang in enumerate([-56, -28, 0, 28, 56]):
            bones.append({
                "name": f"blade_{i}", "parent": "root", "pivot": [0, 4, 0],
                "rotation": [0, 0, ang],
                "cubes": [
                    {"origin": [-1.4, 4, -0.4], "size": [2.8, 12, 0.8], "uv": [12, 0]},
                    {"origin": [-2.0, 13.5, -0.6], "size": [4.0, 3.8, 1.2], "uv": [26, 0]},
                ]
            })
            idle_b[f"blade_{i}"] = {"rotation": {"0.0": [0, 0, ang * 0.65], "1.0": [0, 0, ang * 0.78], "2.0": [0, 0, ang * 0.65]}}
            act_b[f"blade_{i}"] = {"rotation": {"0.0": [0, 0, ang * 1.15], "0.3": [0, 0, ang * 1.05], "0.6": [0, 0, ang * 1.15]}}
        c.box_uv(0, 0, 2, 3, 1, m, trim=a)
        c.box_uv(12, 0, 3, 12, 1, p, trim=a)
        c.box_uv(26, 0, 4, 4, 1, a, trim=g)
        c.fill_rect(28, 2, 2, 2, g, glow=g)
        anims = {
            "idle": {"loop": True, "animation_length": 2.0, "bones": idle_b},
            "active": {"loop": True, "animation_length": 0.6, "bones": act_b},
        }
    else: # dragon Jian sword
        bones = [
            {"name": "root", "pivot": [0, 4, 0], "cubes": [
                {"origin": [-0.9, -4, -0.9], "size": [1.8, 8, 1.8], "uv": [0, 0]},
                {"origin": [-1.5, -6, -1.5], "size": [3.0, 2.2, 3.0], "uv": [12, 0]},
                {"origin": [-3.6, 3.8, -1.4], "size": [7.2, 2.4, 2.8], "uv": [0, 12]},
                {"origin": [-0.7, 6.2, -1.8], "size": [1.4, 20, 3.6], "uv": [26, 0]},
                {"origin": [-0.5, 26.2, -1.2], "size": [1.0, 5, 2.4], "uv": [42, 0]},
            ]},
            {"name": "tassel", "parent": "root", "pivot": [0, -6, 0], "cubes": [
                {"origin": [-0.8, -11, -0.8], "size": [1.6, 5, 1.6], "uv": [42, 12]}
            ]}
        ]
        c.box_uv(0, 0, 2, 8, 2, p, trim=s)
        c.box_uv(12, 0, 3, 2, 3, a, trim=g)
        c.box_uv(0, 12, 7, 2, 3, a, trim=s)
        c.box_uv(26, 0, 1, 20, 3, m, trim=g)
        c.vline(28, 4, 23, g, glow=g)
        c.box_uv(42, 0, 1, 5, 2, blend(m, (255,255,255), 0.3), glow=g)
        c.box_uv(42, 12, 1, 5, 1, p, trim=a)
        anims = {
            "idle": {"loop": True, "animation_length": 1.4, "bones": {"tassel": {"rotation": {"0.0": [0,0,-14], "0.7": [0,0,14], "1.4": [0,0,-14]}}}},
            "active": {"loop": True, "animation_length": 0.4, "bones": {"tassel": {"rotation": {"0.0": [0,0,-38], "0.2": [0,0,38], "0.4": [0,0,-38]}}}}
        }

    write_json(ASSETS / "geo" / f"weapon_{hid}.geo.json", {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": f"geometry.weapon_{hid}",
                "texture_width": 64, "texture_height": 64,
                "visible_bounds_width": 2.5, "visible_bounds_height": 3.0, "visible_bounds_offset": [0, 0.8, 0]
            },
            "bones": bones
        }]
    })
    write_json(ASSETS / "animations" / f"weapon_{hid}.animation.json", {
        "format_version": "1.8.0", "animations": anims
    })
    c.save(ASSETS / "textures" / "weapon" / f"weapon_{hid}.png", save_glow=True)

# ---------------------------------------------------------------------------
# 3. 3D GECKOLIB SENTIMONSTER (Mayura's Feathered Sapphire Sentinel)
# ---------------------------------------------------------------------------
def build_sentimonster():
    bones = [
        {"name": "root", "pivot": [0, 16, 0], "cubes": []},
        {"name": "torso", "parent": "root", "pivot": [0, 16, 0], "cubes": [
            {"origin": [-5, 14, -3.5], "size": [10, 13, 7], "uv": [0, 0]},
            {"origin": [-3, 18, -4.5], "size": [6, 6, 1.4], "uv": [36, 0]},
            {"origin": [-3.5, 4, -2.5], "size": [7, 10, 5], "uv": [0, 22]},
        ]},
        {"name": "head", "parent": "torso", "pivot": [0, 28, 0], "cubes": [
            {"origin": [-3.5, 28, -3.5], "size": [7, 7, 7], "uv": [36, 10]},
            {"origin": [-1.2, 35, -1.8], "size": [2.4, 5.5, 3.6], "uv": [36, 26]},
        ]},
        {"name": "arm_left", "parent": "torso", "pivot": [6.5, 25, 0], "cubes": [
            {"origin": [5.5, 14, -2], "size": [3, 12, 4], "uv": [0, 40]},
            {"origin": [6.2, 4, -1.2], "size": [1.6, 10, 2.4], "uv": [16, 40]},
        ]},
        {"name": "arm_right", "parent": "torso", "pivot": [-6.5, 25, 0], "cubes": [
            {"origin": [-8.5, 14, -2], "size": [3, 12, 4], "uv": [0, 40]},
            {"origin": [-7.8, 4, -1.2], "size": [1.6, 10, 2.4], "uv": [16, 40]},
        ]},
        {"name": "wing_fan", "parent": "torso", "pivot": [0, 22, 4], "cubes": [
            {"origin": [-16, 18, 4], "size": [32, 16, 1.2], "uv": [26, 40]},
        ]}
    ]
    write_json(ASSETS / "geo" / "sentimonster.geo.json", {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.sentimonster",
                "texture_width": 128, "texture_height": 64,
                "visible_bounds_width": 3.0, "visible_bounds_height": 3.5, "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": bones
        }]
    })
    write_json(ASSETS / "animations" / "sentimonster.animation.json", {
        "format_version": "1.8.0",
        "animations": {
            "idle": {"loop": True, "animation_length": 2.0, "bones": {
                "torso": {"position": {"0.0": [0,0,0], "1.0": [0,2.5,0], "2.0": [0,0,0]}},
                "wing_fan": {"rotation": {"0.0": [12,0,0], "1.0": [22,0,0], "2.0": [12,0,0]}},
            }},
            "attack": {"loop": False, "animation_length": 0.5, "bones": {
                "arm_right": {"rotation": {"0.0": [0,0,0], "0.18": [-135, 20, -25], "0.32": [-25, -40, 20], "0.5": [0,0,0]}},
                "arm_left": {"rotation": {"0.0": [0,0,0], "0.18": [-95, -20, 25], "0.32": [-15, 35, -20], "0.5": [0,0,0]}},
                "torso": {"rotation": {"0.0": [0,0,0], "0.25": [24, -30, 0], "0.5": [0,0,0]}}
            }}
        }
    })
    c = Canvas(128, 64)
    indigo, deep, teal, mag = hex_rgb("#1B3B8C"), hex_rgb("#0D1A40"), hex_rgb("#1CCAD8"), hex_rgb("#FF4FD8")
    c.box_uv(0, 0, 10, 13, 7, indigo, trim=teal)
    c.box_uv(36, 0, 6, 6, 1, teal, trim=mag)
    c.disc(40, 4, 2.0, mag, glow=mag)
    c.put(40, 4, (255,255,255), glow=(255,255,255))
    c.box_uv(0, 22, 7, 10, 5, deep, trim=teal)
    c.box_uv(36, 10, 7, 7, 7, deep, trim=teal)
    c.hline(44, 48, 20, mag, glow=mag)
    c.box_uv(36, 26, 2, 5, 3, teal, trim=mag)
    c.box_uv(0, 40, 3, 12, 4, indigo, trim=teal)
    c.box_uv(16, 40, 1, 10, 2, teal, trim=mag)
    c.fill_rect(18, 42, 2, 10, teal, glow=teal)
    c.box_uv(26, 40, 32, 16, 1, indigo, trim=teal, a=215)
    for px in (32, 39, 46, 53):
        c.disc(px, 46, 2.0, teal, glow=teal)
        c.disc(px, 46, 1.0, mag, glow=mag)
    c.save(ASSETS / "textures" / "entity" / "sentimonster.png", save_glow=True)

# ---------------------------------------------------------------------------
# 4. CRISP 16x16 ITEM ICONS (Jewels, Miracle Box, Suit Pieces)
# ---------------------------------------------------------------------------
def build_icons():
    for hid, h in HEROES.items():
        p, s, a, g, m = h["primary"], h["secondary"], h["accent"], h["glow"], h["metal"]
        # Miraculous jewel icon
        c = Canvas(16, 16)
        if hid == "ladybug":
            c.disc(5, 8, 3.2, p, shade_disc=True)
            c.disc(11, 8, 3.2, p, shade_disc=True)
            for dx, dy in [(4,7),(6,7),(5,8),(4,9),(6,9),(10,7),(12,7),(11,8),(10,9),(12,9)]:
                c.put(dx, dy, s)
            c.put(4, 6, (255,180,195))
            c.put(10, 6, (255,180,195))
        elif hid == "cat":
            c.disc(8, 9, 4.8, s, shade_disc=True)
            c.disc(8, 10, 2.6, (0,0,0), a=0)
            c.fill_rect(6, 4, 5, 4, p)
            c.put(8, 6, g); c.put(7, 5, g); c.put(9, 5, g); c.put(8, 4, g)
        elif hid == "fox":
            c.hline(5, 10, 3, m); c.vline(5, 3, 6, m); c.vline(10, 3, 6, m)
            c.fill_rect(6, 6, 4, 5, p)
            c.fill_rect(7, 11, 2, 3, s)
            c.put(7, 7, a)
        elif hid == "turtle":
            c.disc(8, 8, 5.0, a)
            c.disc(8, 8, 3.2, (0,0,0), a=0)
            c.disc(8, 5, 2.6, g, shade_disc=True)
            c.put(8, 5, p)
        elif hid == "bee":
            c.fill_rect(4, 4, 8, 3, m)
            for tx in (5, 7, 9, 11):
                c.vline(tx, 7, 12, p)
            c.disc(8, 5, 1.5, s)
            c.put(8, 5, g)
        elif hid == "butterfly":
            c.disc(5, 8, 3.0, g, shade_disc=True)
            c.disc(11, 8, 3.0, g, shade_disc=True)
            c.fill_rect(7, 4, 2, 8, m)
            c.put(7, 7, p); c.put(8, 8, p)
        elif hid == "peacock":
            for fx in (4, 6, 8, 10, 12):
                c.vline(fx, 5, 10, a if fx % 4 == 0 else p)
                c.put(fx, 4, g)
            c.fill_rect(6, 10, 4, 3, m)
        else: # dragon choker
            c.hline(3, 12, 8, s); c.hline(3, 12, 9, p)
            c.disc(8, 8, 2.6, a, shade_disc=True)
            c.put(8, 8, g)
        c.outline_16((18, 16, 26))
        c.save(ASSETS / "textures" / "item" / f"miraculous_{hid}.png")

        # Suit piece 16x16 icons (helmet, chestplate, leggings, boots)
        for slot in ("helmet", "chestplate", "leggings", "boots"):
            sc = Canvas(16, 16)
            if slot == "helmet":
                sc.fill_rect(4, 4, 8, 7, p)
                sc.fill_rect(5, 7, 6, 2, s)
                sc.put(6, 7, g); sc.put(9, 7, g)
            elif slot == "chestplate":
                sc.fill_rect(4, 3, 8, 10, p)
                sc.fill_rect(2, 3, 2, 6, p)
                sc.fill_rect(12, 3, 2, 6, p)
                sc.fill_rect(6, 5, 4, 2, a)
                sc.put(8, 6, g)
            elif slot == "leggings":
                sc.fill_rect(4, 3, 8, 4, p)
                sc.fill_rect(4, 7, 3, 6, p)
                sc.fill_rect(9, 7, 3, 6, p)
                sc.hline(4, 11, 3, s)
            else:
                sc.fill_rect(4, 7, 3, 6, s)
                sc.fill_rect(9, 7, 3, 6, s)
                sc.hline(3, 6, 12, a)
                sc.hline(9, 12, 12, a)
            sc.outline_16((18, 16, 26))
            sc.save(ASSETS / "textures" / "item" / f"suit_{hid}_{slot}.png")

    # Miracle Box icon (iconic crimson & gold octagonal jewel chest)
    mb = Canvas(16, 16)
    mb.fill_rect(3, 4, 10, 9, hex_rgb("#9E1124"))
    mb.hline(4, 11, 3, hex_rgb("#D41A33"))
    mb.hline(3, 12, 8, hex_rgb("#F2C14E"))
    mb.fill_rect(6, 6, 4, 4, hex_rgb("#1A141A"))
    mb.put(7, 7, hex_rgb("#F2C14E")); mb.put(8, 8, hex_rgb("#F2C14E"))
    mb.put(8, 7, hex_rgb("#FF4D6D")); mb.put(7, 8, hex_rgb("#39FF7A"))
    mb.outline_16((20, 12, 16))
    mb.save(ASSETS / "textures" / "item" / "miracle_box.png")

# ---------------------------------------------------------------------------
# 5. ITEM MODELS, RECIPES, AND LANG
# ---------------------------------------------------------------------------
def build_models_recipes_lang():
    lang = {
        "itemGroup.miraculousmod.miraculous": "Miraculous: Kwami Awakening",
        "key.categories.miraculousmod": "Miraculous Mod",
        "key.miraculousmod.transform": "Transform / Detransform",
        "key.miraculousmod.ability_r": "Signature Move (R)",
        "key.miraculousmod.ability_z": "Tactical Skill (Z)",
        "key.miraculousmod.ability_g": "Special Power / Ultimate (G)",
        "item.miraculousmod.miracle_box": "Chinese Miracle Box",
        "entity.miraculousmod.thrown_shield": "Carapace's Shield",
        "entity.miraculousmod.akuma": "Akuma",
        "entity.miraculousmod.feather_projectile": "Amok Feather",
        "entity.miraculousmod.mirage_decoy": "Mirage Decoy",
        "entity.miraculousmod.sentimonster": "Senti-Guardian",
    }

    write_json(ASSETS / "models" / "item" / "miracle_box.json", {
        "parent": "item/generated",
        "textures": {"layer0": "miraculousmod:item/miracle_box"}
    })

    # Miracle Box crafting recipe
    write_json(DATA / "recipes" / "miracle_box.json", {
        "type": "minecraft:crafting_shaped",
        "pattern": ["GNG", "RDR", "GGG"],
        "key": {
            "G": {"item": "minecraft:gold_ingot"},
            "N": {"item": "minecraft:nether_star"},
            "R": {"item": "minecraft:redstone_block"},
            "D": {"item": "minecraft:diamond"}
        },
        "result": {"item": "miraculousmod:miracle_box"}
    })

    recipe_cores = {
        "ladybug": "minecraft:redstone_block",
        "cat": "minecraft:emerald_block",
        "fox": "minecraft:blaze_powder",
        "turtle": "minecraft:scute",
        "bee": "minecraft:honeycomb_block",
        "butterfly": "minecraft:amethyst_block",
        "peacock": "minecraft:prismarine_crystals",
        "dragon": "minecraft:lightning_rod",
    }

    for hid, h in HEROES.items():
        lang[f"item.miraculousmod.miraculous_{hid}"] = h["jewel"]
        lang[f"item.miraculousmod.weapon_{hid}"] = h["weapon"]
        lang[f"item.miraculousmod.suit_{hid}_helmet"] = f"{h['name']} Mask"
        lang[f"item.miraculousmod.suit_{hid}_chestplate"] = f"{h['name']} Suit"
        lang[f"item.miraculousmod.suit_{hid}_leggings"] = f"{h['name']} Leggings"
        lang[f"item.miraculousmod.suit_{hid}_boots"] = f"{h['name']} Boots"

        write_json(ASSETS / "models" / "item" / f"miraculous_{hid}.json", {
            "parent": "item/generated",
            "textures": {"layer0": f"miraculousmod:item/miraculous_{hid}"}
        })

        for slot in ("helmet", "chestplate", "leggings", "boots"):
            write_json(ASSETS / "models" / "item" / f"suit_{hid}_{slot}.json", {
                "parent": "item/generated",
                "textures": {"layer0": f"miraculousmod:item/suit_{hid}_{slot}"}
            })

        # GeoItemRenderer builtin/entity model with clean display transforms
        gui_scale = 0.52 if hid in ("cat", "butterfly", "dragon", "fox") else 0.72
        write_json(ASSETS / "models" / "item" / f"weapon_{hid}.json", {
            "parent": "builtin/entity",
            "gui_light": "front",
            "display": {
                "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
                "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
                "firstperson_righthand": {"rotation": [-12, -10, 6], "translation": [1.5, 1.5, -1.0], "scale": [0.68, 0.68, 0.68]},
                "firstperson_lefthand": {"rotation": [-12, 10, -6], "translation": [1.5, 1.5, -1.0], "scale": [0.68, 0.68, 0.68]},
                "gui": {"rotation": [22, -35, 25], "translation": [0, 0, 0], "scale": [gui_scale, gui_scale, gui_scale]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.55, 0.55, 0.55]},
            }
        })

        write_json(DATA / "recipes" / f"miraculous_{hid}.json", {
            "type": "minecraft:crafting_shaped",
            "pattern": [" G ", "DCD", " G "],
            "key": {
                "G": {"item": "minecraft:gold_ingot"},
                "D": {"item": "minecraft:diamond"},
                "C": {"item": recipe_cores[hid]}
            },
            "result": {"item": f"miraculousmod:miraculous_{hid}"}
        })

    write_json(ASSETS / "lang" / "en_us.json", lang)

def main():
    for hid, h in HEROES.items():
        write_json(ASSETS / "geo" / f"suit_{hid}.geo.json", build_suit_geo(hid))
        build_suit_texture(hid, h)
        write_json(ASSETS / "animations" / f"suit_{hid}.animation.json", build_suit_anim(hid))
        build_weapon(hid, h)
    build_sentimonster()
    build_icons()
    build_models_recipes_lang()
    print(f"Generated GeckoLib assets, textures, glowmasks, icons, recipes & lang for {len(HEROES)} Miraculouses + Sentimonster.")

if __name__ == "__main__":
    main()
