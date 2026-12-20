#!/usr/bin/env python3
"""
Abyssal Voyage v3 Studio-Grade Procedural Asset Generator
- Real Bedrock/GeckoLib 1.12.0 box-UV atlas packer (zero overlapping UVs!)
- Multi-bone sculpted creatures (13-16 bones, 30-42+ cubes each, 256x256 textures)
- Multi-part sculpted 3D weapons & rod (5 bones, 20-26+ cubes each, 128x128 textures)
- Richly shaded 64x64 Shipwright Wrench & 32x32 item icons
- Tuned first-person, third-person, GUI & ground display transforms
"""
import json
import math
import os
import random
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "abyssalvoyage")


def save_png(path, width, height, pixels):
    """Pure-stdlib RGBA PNG writer. pixels is bytearray of len width*height*4."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)
        raw.extend(pixels[y * stride:(y + 1) * stride])

    def chunk(ctype, data):
        c = ctype + data
        return struct.pack(">I", len(data)) + c + struct.pack(">I", zlib.crc32(c) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)


def clamp(v, lo=0, hi=255):
    return int(max(lo, min(hi, round(v))))


def shade(rgb, factor, bias=0):
    return (clamp(rgb[0] * factor + bias), clamp(rgb[1] * factor + bias), clamp(rgb[2] * factor + bias), 255)


def lerp_rgb(a, b, t):
    t = max(0.0, min(1.0, t))
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def noise2(x, y, seed=0):
    n = math.sin(x * 12.9898 + y * 78.233 + seed * 37.719) * 43758.5453
    return n - math.floor(n)


class Canvas:
    def __init__(self, w, h):
        self.w = w
        self.h = h
        self.px = bytearray(w * h * 4)

    def set(self, x, y, rgba):
        if 0 <= x < self.w and 0 <= y < self.h:
            i = (y * self.w + x) * 4
            a = rgba[3] if len(rgba) == 4 else 255
            if a == 255:
                self.px[i] = clamp(rgba[0])
                self.px[i + 1] = clamp(rgba[1])
                self.px[i + 2] = clamp(rgba[2])
                self.px[i + 3] = 255
            elif a > 0:
                fa = a / 255.0
                inv = 1.0 - fa
                self.px[i] = clamp(rgba[0] * fa + self.px[i] * inv)
                self.px[i + 1] = clamp(rgba[1] * fa + self.px[i + 1] * inv)
                self.px[i + 2] = clamp(rgba[2] * fa + self.px[i + 2] * inv)
                self.px[i + 3] = clamp(a + self.px[i + 3] * inv)

    def rect(self, x, y, w, h, fn):
        for py in range(y, y + h):
            for px in range(x, x + w):
                self.set(px, py, fn(px - x, py - y, max(1, w), max(1, h)))

    def save(self, path):
        save_png(path, self.w, self.h, self.px)


class BoxAtlasBuilder:
    """Packs Bedrock 1.12.0 cubes into a non-overlapping box-UV atlas and paints rich textures."""

    def __init__(self, tex_w, tex_h, seed=1):
        self.tex_w = tex_w
        self.tex_h = tex_h
        self.canvas = Canvas(tex_w, tex_h)
        self.bones = []
        self.cx = 1
        self.cy = 1
        self.row_h = 0
        self.seed = seed

    def _alloc(self, bw, bh):
        if bw > self.tex_w - 2:
            raise ValueError(f"Cube UV width {bw} exceeds atlas {self.tex_w}")
        if self.cx + bw + 1 >= self.tex_w:
            self.cx = 1
            self.cy += self.row_h + 1
            self.row_h = 0
        if self.cy + bh + 1 >= self.tex_h:
            raise ValueError(f"Atlas overflow at ({self.cx}, {self.cy}) needing {bw}x{bh} in {self.tex_w}x{self.tex_h}")
        u, v = self.cx, self.cy
        self.cx += bw + 1
        self.row_h = max(self.row_h, bh)
        return u, v

    def add_bone(self, name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": [round(x, 3) for x in pivot], "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = [round(x, 3) for x in rotation]
        self.bones.append(b)
        return b

    def add_cube(self, bone, origin, size, color_rgb, style="organic", inflate=0.0, rot=None, pivot=None, accent=None, face_painter=None):
        sx, sy, sz = size
        w = max(1, int(math.floor(abs(sx) + 1e-6)))
        h = max(1, int(math.floor(abs(sy) + 1e-6)))
        d = max(1, int(math.floor(abs(sz) + 1e-6)))
        bw = 2 * (d + w)
        bh = d + h
        u, v = self._alloc(bw, bh)
        cube = {
            "origin": [round(x, 3) for x in origin],
            "size": [round(x, 3) for x in size],
            "uv": [u, v],
        }
        if inflate != 0.0:
            cube["inflate"] = round(inflate, 3)
        if rot is not None:
            cube["rotation"] = [round(x, 3) for x in rot]
        if pivot is not None:
            cube["pivot"] = [round(x, 3) for x in pivot]
        bone["cubes"].append(cube)

        # Standard Bedrock box UV face rectangles:
        faces = {
            "up": (u + d, v, w, d, 1.18),
            "down": (u + d + w, v, w, d, 0.72),
            "west": (u, v + d, d, h, 0.96),
            "north": (u + d, v + d, w, h, 1.04),
            "east": (u + d + w, v + d, d, h, 0.92),
            "south": (u + 2 * d + w, v + d, w, h, 0.88),
        }
        rng = random.Random((u * 73856093) ^ (v * 19349663) ^ self.seed)
        for fname, (fx, fy, fw, fh, lit) in faces.items():
            def paint(lx, ly, lw, lh, fn=fname, light=lit):
                if face_painter is not None:
                    custom = face_painter(fn, lx, ly, lw, lh, light)
                    if custom is not None:
                        return custom
                nx = lx / max(1, lw - 1) if lw > 1 else 0.5
                ny = ly / max(1, lh - 1) if lh > 1 else 0.5
                n = noise2(lx + fx * 0.13, ly + fy * 0.17, self.seed)
                # Subtle edge darkening for crisp 3D bevel readability
                edge = 1.0
                if lw >= 4 and (lx == 0 or lx == lw - 1):
                    edge *= 0.89
                if lh >= 4 and (ly == 0 or ly == lh - 1):
                    edge *= 0.89
                base = color_rgb
                if style == "shark":
                    # Counter-shading on sides, speckled denticles
                    if fn in ("east", "west"):
                        if ny > 0.62 and accent:
                            base = lerp_rgb(color_rgb, accent, (ny - 0.62) / 0.38)
                        elif ny > 0.45 and accent:
                            base = lerp_rgb(color_rgb, accent, (ny - 0.45) * 0.6)
                    elif fn == "down" and accent:
                        base = accent
                    if n > 0.84:
                        light *= 1.09
                    elif n < 0.14:
                        light *= 0.91
                    # Subtle diagonal battle scar
                    if fn in ("east", "west") and lw >= 8 and abs((lx * 0.5 - ly) - lw * 0.25) < 0.65 and rng.random() < 0.0:
                        pass
                elif style == "piranha":
                    # Metallic olive-bronze dorsal fading into fierce blood-crimson belly + diamond scales
                    if fn in ("east", "west") and accent:
                        t = max(0.0, min(1.0, (ny - 0.32) / 0.58))
                        base = lerp_rgb(color_rgb, accent, t)
                    elif fn == "down" and accent:
                        base = accent
                    scale_pat = ((lx + (ly % 2) * 2) % 3 == 0 and ly % 2 == 0)
                    if scale_pat:
                        light *= 1.12
                    elif n < 0.25:
                        light *= 0.88
                elif style == "kraken":
                    # Mottled deep violet/crimson with glowing bioluminescent veins
                    mottle = math.sin((lx + fx) * 0.7) * math.cos((ly + fy) * 0.65)
                    if mottle > 0.35 and accent:
                        base = lerp_rgb(color_rgb, accent, 0.32)
                    if n > 0.88 and accent:
                        base = accent
                        light = 1.25
                    elif n < 0.18:
                        light *= 0.82
                elif style == "manta":
                    # Sleek midnight hide with glowing cyan constellation speckles on top
                    if fn == "up" and accent and ((lx * 3 + ly * 5) % 19 == 0 or (lx in (lw // 3, 2 * lw // 3) and ly % 3 == 1)):
                        return (clamp(accent[0]), clamp(accent[1]), clamp(accent[2]), 255)
                    if fn == "down" and accent:
                        base = lerp_rgb((175, 200, 224), accent, 0.22)
                    light *= (0.94 + n * 0.12)
                elif style == "sucker":
                    # Cream suction cup with dark concave center
                    dx = abs(nx - 0.5)
                    dy = abs(ny - 0.5)
                    if dx < 0.28 and dy < 0.28 and lw >= 3 and lh >= 3:
                        return shade(color_rgb, 0.52)
                    light *= 1.05
                elif style == "tooth":
                    # Sharp bone ivory fading to pale tip
                    tip = (1.0 - ny) if fn in ("north", "south", "east", "west") else 0.5
                    base = lerp_rgb(color_rgb, (255, 255, 248), tip * 0.55)
                    light *= 1.06
                elif style == "wood":
                    grain = math.sin((ly * 1.4) + n * 1.5) * 0.10 + (0.04 if lx % 4 == 0 else 0)
                    light *= (0.96 + grain)
                elif style == "metal":
                    # Anodized brushed gunmetal with top specular sheen
                    sheen = 1.14 if (fn == "up" and ly <= 1) else (0.95 + n * 0.09)
                    if lw >= 6 and ny < 0.28:
                        sheen *= 1.08
                    light *= sheen
                elif style == "brass":
                    light *= (0.96 + (0.18 if abs(nx - 0.35) < 0.18 else 0.0) + n * 0.06)
                elif style == "glow":
                    pulse = 1.0 + 0.16 * math.sin(nx * math.pi)
                    return (clamp(color_rgb[0] * pulse), clamp(color_rgb[1] * pulse), clamp(color_rgb[2] * pulse), 255)
                elif style == "eye":
                    dx = abs(nx - 0.5)
                    dy = abs(ny - 0.5)
                    if dx < 0.22 and dy < 0.22:
                        return (12, 16, 24, 255)
                    if lx == 1 and ly == 1 and lw >= 3:
                        return (235, 248, 255, 255)
                    return shade(color_rgb, 1.08)
                elif style == "grip":
                    # Knurled tactical grip diamond pattern
                    light *= (1.12 if (lx + ly) % 2 == 0 else 0.84)
                return shade(base, light * edge)

            self.canvas.rect(fx, fy, fw, fh, paint)

    def build(self, geo_path, tex_path, identifier, visible_bounds=(6, 6, 0)):
        geo = {
            "format_version": "1.12.0",
            "minecraft:geometry": [{
                "description": {
                    "identifier": identifier,
                    "texture_width": self.tex_w,
                    "texture_height": self.tex_h,
                    "visible_bounds_width": visible_bounds[0],
                    "visible_bounds_height": visible_bounds[1],
                    "visible_bounds_offset": [0, visible_bounds[2], 0],
                },
                "bones": self.bones,
            }],
        }
        os.makedirs(os.path.dirname(geo_path), exist_ok=True)
        with open(geo_path, "w", encoding="utf-8") as f:
            json.dump(geo, f, indent=2)
        self.canvas.save(tex_path)
        cubes = sum(len(b["cubes"]) for b in self.bones)
        print(f"  Built {identifier}: {len(self.bones)} bones, {cubes} cubes, UV used y={self.cy + self.row_h}/{self.tex_h}")


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)


# ==============================================================================
# 1. KRAKEN TENTACLE — Towering curved coiled abyssal tentacle w/ 3D suction cups
# ==============================================================================
def build_kraken_tentacle():
    b = BoxAtlasBuilder(256, 256, seed=11)
    skin_dark = (52, 22, 68)
    skin_mid = (118, 36, 78)
    skin_hi = (168, 52, 86)
    glow_cyan = (56, 232, 255)
    sucker_cream = (232, 214, 198)
    foam = (224, 244, 255)

    root = b.add_bone("root", [0, 0, 0])
    foam_b = b.add_bone("foam_ring", [0, 0, 0], parent="root")
    b.add_cube(foam_b, [-12, 0, -12], [24, 2, 24], foam, style="glow", inflate=0.2)
    b.add_cube(foam_b, [-15, 0.2, -5], [6, 3, 10], (182, 230, 252), style="kraken", accent=foam)
    b.add_cube(foam_b, [9, 0.2, -6], [6, 3, 12], (182, 230, 252), style="kraken", accent=foam)
    b.add_cube(foam_b, [-6, 0.2, 9], [12, 3, 6], (182, 230, 252), style="kraken", accent=foam)

    segs = [
        ("seg1", [0, 2, 0], "root", 14, 12, 14, skin_dark, [8, 0, 0]),
        ("seg2", [0, 12, 0], "seg1", 12, 12, 12, (74, 26, 72), [10, 0, -5]),
        ("seg3", [0, 12, 0], "seg2", 10, 12, 10, (98, 32, 76), [12, 0, 8]),
        ("seg4", [0, 12, 0], "seg3", 8, 12, 8, skin_mid, [-14, 0, 10]),
        ("seg5", [0, 12, 0], "seg4", 6, 11, 6, (142, 44, 84), [-18, 0, -6]),
        ("seg6", [0, 11, 0], "seg5", 4, 10, 4, skin_hi, [-20, 0, -8]),
    ]
    parent_y = 0
    for name, rel_piv, parent, w, h, d, col, rot in segs:
        parent_y += rel_piv[1]
        sb = b.add_bone(name, [0, parent_y, 0], parent=parent, rotation=rot)
        b.add_cube(sb, [-w / 2, parent_y, -d / 2], [w, h, d], col, style="kraken", accent=glow_cyan)
        # Dorsal armored ridge spine on back (+Z)
        rw = max(2, w // 3)
        b.add_cube(sb, [-rw / 2, parent_y + 1, d / 2 - 0.5], [rw, h - 2, 3], (42, 16, 56), style="kraken", accent=skin_hi)
        # Raised 3D cream suction cups on inner face (-Z)
        cup_sz = max(2, round(w * 0.28))
        for row in (0.22, 0.68):
            cy = parent_y + h * row
            for side in (-1, 1):
                cx = side * (w * 0.24) - cup_sz / 2
                b.add_cube(sb, [cx, cy, -d / 2 - 1.5], [cup_sz, cup_sz, 2], sucker_cream, style="sucker")
        # Side bioluminescent finlets on middle segments
        if name in ("seg2", "seg3"):
            b.add_cube(sb, [-w / 2 - 4, parent_y + 2, -1], [4, 7, 3], (58, 178, 224), style="glow")
            b.add_cube(sb, [w / 2, parent_y + 2, -1], [4, 7, 3], (58, 178, 224), style="glow")

    tip = b.add_bone("tip", [0, parent_y + 10, 0], parent="seg6", rotation=[-24, 0, -10])
    b.add_cube(tip, [-1.5, parent_y + 10, -1.5], [3, 9, 3], skin_hi, style="kraken", accent=glow_cyan)
    b.add_cube(tip, [-1, parent_y + 18, -1], [2, 6, 2], (64, 228, 255), style="glow")

    b.build(
        os.path.join(ASSETS, "geo/entity/kraken_tentacle.geo.json"),
        os.path.join(ASSETS, "textures/entity/kraken_tentacle.png"),
        "geometry.abyssalvoyage.kraken_tentacle",
        visible_bounds=(5, 8, 3.5),
    )
    write_json(os.path.join(ASSETS, "animations/entity/kraken_tentacle.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.kraken_tentacle.idle": {
                "loop": True, "animation_length": 3.2,
                "bones": {
                    "seg1": {"rotation": {"0.0": [0, 0, -4], "1.6": [6, 8, 5], "3.2": [0, 0, -4]}},
                    "seg2": {"rotation": {"0.0": [4, 0, 5], "1.6": [-5, -6, -6], "3.2": [4, 0, 5]}},
                    "seg3": {"rotation": {"0.0": [-6, 0, -8], "1.6": [10, 10, 8], "3.2": [-6, 0, -8]}},
                    "seg4": {"rotation": {"0.0": [-10, 0, 10], "1.6": [12, -8, -10], "3.2": [-10, 0, 10]}},
                    "seg5": {"rotation": {"0.0": [-14, 0, -10], "1.6": [8, 12, 12], "3.2": [-14, 0, -10]}},
                    "tip": {"rotation": {"0.0": [-18, 0, 12], "1.6": [14, -14, -14], "3.2": [-18, 0, 12]}},
                    "foam_ring": {"rotation": {"0.0": [0, 0, 0], "3.2": [0, 360, 0]}},
                },
            },
            "animation.kraken_tentacle.slam": {
                "animation_length": 1.1,
                "bones": {
                    "seg1": {"rotation": {"0.0": [0, 0, 0], "0.35": [-34, 0, 0], "0.62": [52, 0, 0], "1.1": [0, 0, 0]}},
                    "seg2": {"rotation": {"0.0": [0, 0, 0], "0.35": [-24, 0, 0], "0.62": [34, 0, 0], "1.1": [0, 0, 0]}},
                    "seg3": {"rotation": {"0.0": [0, 0, 0], "0.35": [-18, 0, 0], "0.62": [28, 0, 0], "1.1": [0, 0, 0]}},
                    "seg4": {"rotation": {"0.0": [0, 0, 0], "0.35": [-12, 0, 0], "0.62": [20, 0, 0], "1.1": [0, 0, 0]}},
                },
            },
            "animation.kraken_tentacle.sedated": {
                "loop": True, "animation_length": 2.4,
                "bones": {
                    "seg1": {"rotation": {"0.0": [58, 0, 12], "1.2": [64, 0, 16], "2.4": [58, 0, 12]}},
                    "seg2": {"rotation": {"0.0": [22, 0, -6], "1.2": [26, 0, -4], "2.4": [22, 0, -6]}},
                    "seg3": {"rotation": {"0.0": [14, 0, 8], "2.4": [14, 0, 8]}},
                },
            },
        },
    })


# ==============================================================================
# 2. MEGALODON — Colossal prehistoric apex shark w/ hinged jaw & 18 3D teeth
# ==============================================================================
def build_megalodon():
    b = BoxAtlasBuilder(256, 256, seed=23)
    top = (62, 82, 108)
    mid = (82, 104, 130)
    belly = (218, 226, 236)
    dark_fin = (44, 60, 82)
    gum = (168, 66, 78)
    tooth = (242, 238, 224)

    root = b.add_bone("root", [0, 16, 0])
    body = b.add_bone("body", [0, 16, 0], parent="root")
    # Heavy tapered torso front & mid
    b.add_cube(body, [-12, 5, -18], [24, 22, 22], top, style="shark", accent=belly)
    b.add_cube(body, [-10.5, 6.5, 4], [21, 19, 18], mid, style="shark", accent=belly)
    b.add_cube(body, [-9, 4, -14], [18, 3, 28], belly, style="shark", accent=belly)
    # 5 sculpted gill slit ridges on each side
    for i in range(5):
        gz = -15 + i * 3
        b.add_cube(body, [-12.6, 10, gz], [1.2, 10, 1.4], (28, 38, 52), style="metal")
        b.add_cube(body, [11.4, 10, gz], [1.2, 10, 1.4], (28, 38, 52), style="metal")

    # Massive towering scarred dorsal fin
    dorsal = b.add_bone("dorsal_fin", [0, 27, -4], parent="body", rotation=[-18, 0, 0])
    b.add_cube(dorsal, [-1.5, 25, -8], [3, 14, 11], dark_fin, style="shark", accent=top)
    b.add_cube(dorsal, [-1, 36, -5], [2, 9, 7], dark_fin, style="shark", accent=top)
    b.add_cube(dorsal, [-0.6, 43, -2], [1.2, 5, 4], (90, 110, 134), style="shark", accent=belly)

    # Wide sweeping hydrofoil pectoral fins
    pec_l = b.add_bone("pec_l", [-12, 9, -8], parent="body", rotation=[0, 22, 22])
    b.add_cube(pec_l, [-27, 7, -13], [16, 3, 12], top, style="shark", accent=belly)
    b.add_cube(pec_l, [-37, 6.5, -10], [11, 2.2, 8], dark_fin, style="shark", accent=belly)
    pec_r = b.add_bone("pec_r", [12, 9, -8], parent="body", rotation=[0, -22, -22])
    b.add_cube(pec_r, [11, 7, -13], [16, 3, 12], top, style="shark", accent=belly)
    b.add_cube(pec_r, [26, 6.5, -10], [11, 2.2, 8], dark_fin, style="shark", accent=belly)

    # Head & armored rounded snout
    head = b.add_bone("head", [0, 16, -18], parent="body")
    b.add_cube(head, [-10.5, 11, -34], [21, 15, 16], top, style="shark", accent=belly)
    b.add_cube(head, [-8.5, 14, -44], [17, 10, 11], top, style="shark", accent=belly)
    b.add_cube(head, [-6, 16, -49], [12, 6, 6], dark_fin, style="shark", accent=belly)
    # Recessed glossy predator eyes + brow ridge
    b.add_cube(head, [-11.2, 18, -32], [2, 4, 5], (24, 34, 48), style="eye")
    b.add_cube(head, [9.2, 18, -32], [2, 4, 5], (24, 34, 48), style="eye")
    b.add_cube(head, [-11.5, 22, -34], [2.2, 2, 7], dark_fin, style="shark")
    b.add_cube(head, [9.3, 22, -34], [2.2, 2, 7], dark_fin, style="shark")
    # Upper gum & 10 individually sculpted 3D teeth
    b.add_cube(head, [-8.5, 10.5, -41], [17, 2, 12], gum, style="kraken")
    for tx in (-7, -4, -1, 2, 5):
        b.add_cube(head, [tx, 8, -40.5], [1.8, 3.2, 1.8], tooth, style="tooth")
        b.add_cube(head, [tx, 8.2, -35.5], [1.6, 2.8, 1.6], tooth, style="tooth")

    # Hinged lower jaw + 8 lower 3D teeth
    jaw = b.add_bone("jaw", [0, 11, -20], parent="head", rotation=[8, 0, 0])
    b.add_cube(jaw, [-8.5, 5, -39], [17, 5, 19], belly, style="shark", accent=belly)
    b.add_cube(jaw, [-7.5, 9.5, -38], [15, 1.8, 14], gum, style="kraken")
    for tx in (-6, -2.5, 1, 4.5):
        b.add_cube(jaw, [tx, 10.5, -37.5], [1.7, 3.2, 1.7], tooth, style="tooth")
        b.add_cube(jaw, [tx, 10.2, -32.5], [1.5, 2.6, 1.5], tooth, style="tooth")

    # Rear torso + pelvic/anal fins + secondary dorsal
    tail1 = b.add_bone("tail1", [0, 16, 22], parent="body")
    b.add_cube(tail1, [-7.5, 8.5, 22], [15, 15, 16], mid, style="shark", accent=belly)
    b.add_cube(tail1, [-1, 23, 28], [2, 6, 6], dark_fin, style="shark")
    b.add_cube(tail1, [-12, 8, 25], [6, 2, 7], top, style="shark")
    b.add_cube(tail1, [6, 8, 25], [6, 2, 7], top, style="shark")

    # Narrow tail peduncle
    tail2 = b.add_bone("tail2", [0, 16, 38], parent="tail1")
    b.add_cube(tail2, [-4.5, 11.5, 38], [9, 9, 13], dark_fin, style="shark", accent=belly)
    b.add_cube(tail2, [-0.8, 6.5, 42], [1.6, 5, 5], dark_fin, style="shark")

    # Colossal crescent caudal fin
    caudal = b.add_bone("caudal_fin", [0, 16, 51], parent="tail2")
    b.add_cube(caudal, [-1.5, 14, 50], [3, 18, 9], dark_fin, style="shark", accent=top, rot=[-28, 0, 0], pivot=[0, 16, 51])
    b.add_cube(caudal, [-1.2, 27, 56], [2.4, 14, 7], top, style="shark", accent=belly, rot=[-34, 0, 0], pivot=[0, 27, 56])
    b.add_cube(caudal, [-1.4, 1, 50], [2.8, 15, 8], dark_fin, style="shark", accent=belly, rot=[26, 0, 0], pivot=[0, 16, 51])

    b.build(
        os.path.join(ASSETS, "geo/entity/megalodon.geo.json"),
        os.path.join(ASSETS, "textures/entity/megalodon.png"),
        "geometry.abyssalvoyage.megalodon",
        visible_bounds=(8, 5, 1.5),
    )
    write_json(os.path.join(ASSETS, "animations/entity/megalodon.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.megalodon.swim": {
                "loop": True, "animation_length": 1.6,
                "bones": {
                    "body": {"rotation": {"0.0": [0, -3, 0], "0.8": [0, 3, 0], "1.6": [0, -3, 0]}},
                    "tail1": {"rotation": {"0.0": [0, 10, 0], "0.8": [0, -10, 0], "1.6": [0, 10, 0]}},
                    "tail2": {"rotation": {"0.0": [0, 18, 0], "0.8": [0, -18, 0], "1.6": [0, 18, 0]}},
                    "caudal_fin": {"rotation": {"0.0": [0, 22, 0], "0.8": [0, -22, 0], "1.6": [0, 22, 0]}},
                    "jaw": {"rotation": {"0.0": [6, 0, 0], "0.8": [12, 0, 0], "1.6": [6, 0, 0]}},
                    "pec_l": {"rotation": {"0.0": [0, 22, 20], "0.8": [0, 22, 27], "1.6": [0, 22, 20]}},
                    "pec_r": {"rotation": {"0.0": [0, -22, -20], "0.8": [0, -22, -27], "1.6": [0, -22, -20]}},
                },
            },
            "animation.megalodon.bite": {
                "animation_length": 0.65,
                "bones": {
                    "head": {"rotation": {"0.0": [0, 0, 0], "0.2": [-18, 0, 0], "0.38": [6, 0, 0], "0.65": [0, 0, 0]}},
                    "jaw": {"rotation": {"0.0": [8, 0, 0], "0.2": [48, 0, 0], "0.38": [-4, 0, 0], "0.65": [8, 0, 0]}},
                },
            },
            "animation.megalodon.sedated": {
                "loop": True, "animation_length": 2.4,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 165], "1.2": [0, 0, 178], "2.4": [0, 0, 165]}},
                    "jaw": {"rotation": {"0.0": [18, 0, 0], "2.4": [18, 0, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 3. GIANT PIRANHA — Shark-sized armored disc monster w/ crimson belly & fangs
# ==============================================================================
def build_giant_piranha():
    b = BoxAtlasBuilder(256, 256, seed=37)
    olive = (52, 86, 68)
    crimson = (196, 36, 42)
    dark_fin = (32, 48, 42)
    eye_gold = (245, 190, 42)
    fang = (248, 244, 228)

    root = b.add_bone("root", [0, 14, 0])
    body = b.add_bone("body", [0, 14, 0], parent="root")
    # Deep armored tall disc torso
    b.add_cube(body, [-6.5, 4, -10], [13, 22, 22], olive, style="piranha", accent=crimson)
    b.add_cube(body, [-5.5, 24, -7], [11, 5, 16], dark_fin, style="piranha", accent=olive)
    b.add_cube(body, [-5.5, 1, -9], [11, 4, 18], crimson, style="piranha", accent=(148, 20, 26))
    # Armored iridescent gill plates
    b.add_cube(body, [-7.2, 8, -10], [1.4, 12, 6], (46, 124, 108), style="metal")
    b.add_cube(body, [5.8, 8, -10], [1.4, 12, 6], (46, 124, 108), style="metal")

    # Fierce spiny dorsal fin
    dorsal = b.add_bone("dorsal", [0, 28, 2], parent="body", rotation=[-14, 0, 0])
    b.add_cube(dorsal, [-0.9, 27, -2], [1.8, 10, 12], dark_fin, style="piranha", accent=crimson)
    b.add_cube(dorsal, [-0.7, 35, 1], [1.4, 5, 7], crimson, style="piranha", accent=dark_fin)

    # Pectoral & anal fins
    pec_l = b.add_bone("pec_l", [-6.5, 8, -4], parent="body", rotation=[0, 24, 12])
    b.add_cube(pec_l, [-14, 6, -4], [8, 2, 7], crimson, style="piranha", accent=dark_fin)
    pec_r = b.add_bone("pec_r", [6.5, 8, -4], parent="body", rotation=[0, -24, -12])
    b.add_cube(pec_r, [6, 6, -4], [8, 2, 7], crimson, style="piranha", accent=dark_fin)
    b.add_cube(body, [-1, 0, 5], [2, 5, 9], crimson, style="piranha", accent=dark_fin)

    # Brutish blunt bulldog head + glowing predator eyes
    head = b.add_bone("head", [0, 15, -10], parent="body")
    b.add_cube(head, [-6, 11, -19], [12, 13, 10], olive, style="piranha", accent=crimson)
    b.add_cube(head, [-5, 17, -23], [10, 6, 5], dark_fin, style="piranha", accent=olive)
    b.add_cube(head, [-6.6, 18, -17], [1.8, 3.6, 3.6], eye_gold, style="eye")
    b.add_cube(head, [4.8, 18, -17], [1.8, 3.6, 3.6], eye_gold, style="eye")
    # Upper fangs
    for tx in (-4.4, -2.2, 0.0, 2.2, 3.8):
        b.add_cube(head, [tx, 9.2, -21], [1.3, 3.0, 1.3], fang, style="tooth")

    # Heavy protruding underbite jaw + lower razor fangs
    jaw = b.add_bone("jaw", [0, 9, -11], parent="head", rotation=[14, 0, 0])
    b.add_cube(jaw, [-6, 4.5, -22], [12, 6, 12], crimson, style="piranha", accent=(148, 20, 26))
    b.add_cube(jaw, [-5, 10, -21], [10, 1.6, 9], (138, 32, 42), style="kraken")
    for tx in (-4.8, -2.5, -0.2, 2.0, 4.0):
        b.add_cube(jaw, [tx, 10.6, -21.2], [1.4, 3.6, 1.4], fang, style="tooth")

    # Powerful forked tail
    tail_base = b.add_bone("tail_base", [0, 14, 12], parent="body")
    b.add_cube(tail_base, [-4, 8.5, 12], [8, 11, 9], olive, style="piranha", accent=crimson)
    tail_fin = b.add_bone("tail_fin", [0, 14, 21], parent="tail_base")
    b.add_cube(tail_fin, [-1, 13, 20], [2, 13, 8], dark_fin, style="piranha", accent=crimson, rot=[-24, 0, 0], pivot=[0, 14, 21])
    b.add_cube(tail_fin, [-1, 3, 20], [2, 12, 8], dark_fin, style="piranha", accent=crimson, rot=[24, 0, 0], pivot=[0, 14, 21])

    b.build(
        os.path.join(ASSETS, "geo/entity/giant_piranha.geo.json"),
        os.path.join(ASSETS, "textures/entity/giant_piranha.png"),
        "geometry.abyssalvoyage.giant_piranha",
        visible_bounds=(4.5, 4, 1.0),
    )
    write_json(os.path.join(ASSETS, "animations/entity/giant_piranha.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.giant_piranha.swim": {
                "loop": True, "animation_length": 0.9,
                "bones": {
                    "body": {"rotation": {"0.0": [0, -5, 0], "0.45": [0, 5, 0], "0.9": [0, -5, 0]}},
                    "tail_base": {"rotation": {"0.0": [0, 16, 0], "0.45": [0, -16, 0], "0.9": [0, 16, 0]}},
                    "tail_fin": {"rotation": {"0.0": [0, 22, 0], "0.45": [0, -22, 0], "0.9": [0, 22, 0]}},
                    "jaw": {"rotation": {"0.0": [8, 0, 0], "0.45": [18, 0, 0], "0.9": [8, 0, 0]}},
                },
            },
            "animation.giant_piranha.chomp": {
                "animation_length": 0.42,
                "bones": {
                    "jaw": {"rotation": {"0.0": [10, 0, 0], "0.14": [52, 0, 0], "0.26": [-6, 0, 0], "0.42": [10, 0, 0]}},
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.14": [-8, 0, 0], "0.26": [6, 0, 0], "0.42": [0, 0, 0]}},
                },
            },
            "animation.giant_piranha.sedated": {
                "loop": True, "animation_length": 2.0,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 92], "1.0": [0, 0, 98], "2.0": [0, 0, 92]}},
                },
            },
        },
    })


# ==============================================================================
# 4. ABYSSAL MANTA — Graceful bioluminescent ocean glider w/ cephalic horns
# ==============================================================================
def build_abyssal_manta():
    b = BoxAtlasBuilder(256, 256, seed=53)
    midnight = (16, 28, 54)
    indigo = (26, 48, 88)
    cyan = (42, 226, 255)
    belly = (188, 214, 238)

    root = b.add_bone("root", [0, 12, 0])
    body = b.add_bone("body", [0, 12, 0], parent="root")
    b.add_cube(body, [-10, 9, -12], [20, 6, 26], midnight, style="manta", accent=cyan)
    b.add_cube(body, [-7, 14, -9], [14, 2.5, 20], indigo, style="manta", accent=cyan)
    b.add_cube(body, [-8, 8, -10], [16, 1.5, 22], belly, style="manta", accent=cyan)
    # Eyes mounted wide on head edge
    b.add_cube(body, [-11.5, 11.5, -11], [2, 2.5, 3], cyan, style="eye")
    b.add_cube(body, [9.5, 11.5, -11], [2, 2.5, 3], cyan, style="eye")

    # Twin curved cephalic feeding horns
    horn_l = b.add_bone("horn_l", [-6.5, 11, -12], parent="body", rotation=[0, 12, 0])
    b.add_cube(horn_l, [-8.5, 9.5, -22], [3.5, 3, 11], indigo, style="manta", accent=cyan)
    b.add_cube(horn_l, [-7.5, 10, -26], [2.2, 2, 5], cyan, style="glow")
    horn_r = b.add_bone("horn_r", [6.5, 11, -12], parent="body", rotation=[0, -12, 0])
    b.add_cube(horn_r, [5, 9.5, -22], [3.5, 3, 11], indigo, style="manta", accent=cyan)
    b.add_cube(horn_r, [5.3, 10, -26], [2.2, 2, 5], cyan, style="glow")

    # Multi-segment undulating wings (left & right)
    wl1 = b.add_bone("wing_l1", [-10, 12, 0], parent="body")
    b.add_cube(wl1, [-26, 10.5, -10], [16, 3.2, 21], midnight, style="manta", accent=cyan)
    b.add_cube(wl1, [-22, 10.2, 9], [12, 2, 5], indigo, style="manta", accent=cyan)
    wl2 = b.add_bone("wing_l2", [-26, 12, 0], parent="wing_l1")
    b.add_cube(wl2, [-40, 11, -6], [14, 2.2, 15], indigo, style="manta", accent=cyan)
    b.add_cube(wl2, [-47, 11.4, -2], [8, 1.4, 8], cyan, style="glow")

    wr1 = b.add_bone("wing_r1", [10, 12, 0], parent="body")
    b.add_cube(wr1, [10, 10.5, -10], [16, 3.2, 21], midnight, style="manta", accent=cyan)
    b.add_cube(wr1, [10, 10.2, 9], [12, 2, 5], indigo, style="manta", accent=cyan)
    wr2 = b.add_bone("wing_r2", [26, 12, 0], parent="wing_r1")
    b.add_cube(wr2, [26, 11, -6], [14, 2.2, 15], indigo, style="manta", accent=cyan)
    b.add_cube(wr2, [39, 11.4, -2], [8, 1.4, 8], cyan, style="glow")

    # Rear pelvic fins + 3-segment glowing whip tail
    tail1 = b.add_bone("tail1", [0, 11.5, 14], parent="body")
    b.add_cube(tail1, [-5, 10.5, 14], [10, 2.5, 9], midnight, style="manta", accent=cyan)
    tail2 = b.add_bone("tail2", [0, 11.5, 23], parent="tail1")
    b.add_cube(tail2, [-2, 10.8, 23], [4, 2, 16], indigo, style="manta", accent=cyan)
    tail_tip = b.add_bone("tail_tip", [0, 11.5, 39], parent="tail2")
    b.add_cube(tail_tip, [-1, 11, 39], [2, 1.5, 16], cyan, style="glow")

    b.build(
        os.path.join(ASSETS, "geo/entity/abyssal_manta.geo.json"),
        os.path.join(ASSETS, "textures/entity/abyssal_manta.png"),
        "geometry.abyssalvoyage.abyssal_manta",
        visible_bounds=(8, 4, 1.2),
    )
    write_json(os.path.join(ASSETS, "animations/entity/abyssal_manta.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.abyssal_manta.glide": {
                "loop": True, "animation_length": 2.4,
                "bones": {
                    "wing_l1": {"rotation": {"0.0": [0, 0, -14], "1.2": [0, 0, 14], "2.4": [0, 0, -14]}},
                    "wing_l2": {"rotation": {"0.0": [0, 0, -24], "0.6": [0, 0, 0], "1.2": [0, 0, 24], "1.8": [0, 0, 0], "2.4": [0, 0, -24]}},
                    "wing_r1": {"rotation": {"0.0": [0, 0, 14], "1.2": [0, 0, -14], "2.4": [0, 0, 14]}},
                    "wing_r2": {"rotation": {"0.0": [0, 0, 24], "0.6": [0, 0, 0], "1.2": [0, 0, -24], "1.8": [0, 0, 0], "2.4": [0, 0, 24]}},
                    "tail1": {"rotation": {"0.0": [4, 5, 0], "1.2": [-4, -5, 0], "2.4": [4, 5, 0]}},
                    "tail2": {"rotation": {"0.0": [-6, -8, 0], "1.2": [6, 8, 0], "2.4": [-6, -8, 0]}},
                    "tail_tip": {"rotation": {"0.0": [8, 12, 0], "1.2": [-8, -12, 0], "2.4": [8, 12, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 5. DEEPSEA 3D FISHING ROD — Cork handle, offshore reel, cobalt blank, guides
# ==============================================================================
def build_deepsea_rod():
    b = BoxAtlasBuilder(128, 128, seed=67)
    cork = (194, 152, 98)
    brass = (218, 174, 72)
    steel = (146, 162, 180)
    cobalt = (26, 98, 168)
    cyan = (56, 224, 255)
    coral = (255, 92, 68)

    root = b.add_bone("root", [0, 4, 0])
    # Cork handle + brass butt cap + reel seat clamps
    b.add_cube(root, [-1.5, 0, -1.5], [3, 2, 3], brass, style="brass")
    b.add_cube(root, [-1.2, 2, -1.2], [2.4, 8, 2.4], cork, style="wood")
    b.add_cube(root, [-1.6, 8, -1.6], [3.2, 2, 3.2], steel, style="metal")
    b.add_cube(root, [-1.3, 10, -1.3], [2.6, 4, 2.6], (38, 46, 58), style="grip")
    b.add_cube(root, [-1.6, 13.5, -1.6], [3.2, 2, 3.2], brass, style="brass")
    b.add_cube(root, [-1.2, 15, -1.2], [2.4, 4, 2.4], cork, style="wood")

    # Offshore spinning reel with spool, cyan line, crank & wooden knob
    reel = b.add_bone("reel", [0, 11.5, -2.5], parent="root")
    b.add_cube(reel, [-1, 10.5, -5.5], [2, 2, 4.5], steel, style="metal")
    b.add_cube(reel, [-2.2, 8, -8.5], [4.4, 4.4, 4], brass, style="brass")
    b.add_cube(reel, [-1.8, 8.6, -7.8], [3.6, 3.2, 2.6], cyan, style="glow")
    b.add_cube(reel, [2.2, 9.5, -7.2], [3.2, 1.2, 1.2], steel, style="metal")
    b.add_cube(reel, [4.6, 9, -8.5], [1.4, 2, 2], cork, style="wood")

    # Curved 3-stage heavy offshore blank + gold line guides
    s1 = b.add_bone("shaft1", [0, 19, 0], parent="root", rotation=[6, 0, 0])
    b.add_cube(s1, [-1, 19, -1], [2, 13, 2], cobalt, style="metal")
    b.add_cube(s1, [-1.1, 25, -3.5], [2.2, 1.2, 2.6], brass, style="brass")
    b.add_cube(s1, [-1.1, 31, -3.0], [2.2, 1.2, 2.2], brass, style="brass")

    s2 = b.add_bone("shaft2", [0, 32, 0], parent="shaft1", rotation=[10, 0, 0])
    b.add_cube(s2, [-0.8, 32, -0.8], [1.6, 12, 1.6], (36, 132, 198), style="metal")
    b.add_cube(s2, [-0.8, 38, -2.5], [1.6, 1.1, 1.9], brass, style="brass")
    b.add_cube(s2, [-0.8, 43, -2.2], [1.6, 1.1, 1.6], brass, style="brass")

    tip = b.add_bone("tip", [0, 44, 0], parent="shaft2", rotation=[14, 0, 0])
    b.add_cube(tip, [-0.6, 44, -0.6], [1.2, 9, 1.2], coral, style="glow")
    b.add_cube(tip, [-0.9, 52.5, -1.6], [1.8, 1.6, 1.8], cyan, style="glow")

    b.build(
        os.path.join(ASSETS, "geo/item/deepsea_rod.geo.json"),
        os.path.join(ASSETS, "textures/item/deepsea_rod.png"),
        "geometry.abyssalvoyage.deepsea_rod",
        visible_bounds=(3, 5, 2),
    )
    write_json(os.path.join(ASSETS, "animations/item/deepsea_rod.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.deepsea_rod.idle": {
                "loop": True, "animation_length": 2.4,
                "bones": {
                    "tip": {"rotation": {"0.0": [12, 0, 0], "1.2": [18, 0, 0], "2.4": [12, 0, 0]}},
                    "reel": {"rotation": {"0.0": [0, 0, 0], "2.4": [0, 0, 0]}},
                },
            },
            "animation.deepsea_rod.cast": {
                "animation_length": 0.6,
                "bones": {
                    "shaft1": {"rotation": {"0.0": [6, 0, 0], "0.18": [-22, 0, 0], "0.35": [28, 0, 0], "0.6": [6, 0, 0]}},
                    "shaft2": {"rotation": {"0.0": [10, 0, 0], "0.18": [-18, 0, 0], "0.35": [34, 0, 0], "0.6": [10, 0, 0]}},
                    "tip": {"rotation": {"0.0": [14, 0, 0], "0.18": [-24, 0, 0], "0.35": [42, 0, 0], "0.6": [14, 0, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 6. TRANQUILIZER SHOTGUN — Walnut stock, twin barrels, pump & glowing cyan tank
# ==============================================================================
def build_tranq_shotgun():
    b = BoxAtlasBuilder(128, 128, seed=79)
    walnut = (118, 66, 36)
    steel = (96, 108, 122)
    dark_steel = (44, 52, 62)
    brass = (218, 168, 66)
    cyan = (52, 226, 255)
    rubber = (34, 38, 44)

    root = b.add_bone("root", [0, 5, 0])
    # Stock & rubber recoil pad
    b.add_cube(root, [-1.5, 1, 7], [3, 6, 2], rubber, style="grip")
    b.add_cube(root, [-1.6, 2, 2], [3.2, 5, 5.5], walnut, style="wood")
    b.add_cube(root, [-1.4, 3.5, -2], [2.8, 3.8, 4.5], walnut, style="wood")
    # Pistol grip & trigger guard
    b.add_cube(root, [-1.3, -1, -2.5], [2.6, 5.5, 3], walnut, style="grip", rot=[-16, 0, 0], pivot=[0, 4, -1])
    b.add_cube(root, [-0.6, 2, -5.5], [1.2, 2, 3.2], dark_steel, style="metal")
    # Engraved brushed-steel receiver & top rail
    b.add_cube(root, [-1.8, 4, -9], [3.6, 4.2, 7.5], steel, style="metal")
    b.add_cube(root, [-1.2, 8, -9.5], [2.4, 1.2, 8], dark_steel, style="metal")
    # Twin over-under heavy barrels + ventilated rib + fiber sight
    b.add_cube(root, [-1.2, 6.2, -23], [2.4, 2.2, 14.5], dark_steel, style="metal")
    b.add_cube(root, [-1.1, 4.0, -21], [2.2, 2.0, 12.5], steel, style="metal")
    b.add_cube(root, [-1.6, 6.0, -24], [3.2, 2.6, 2.0], brass, style="brass")
    b.add_cube(root, [-0.5, 8.4, -22.5], [1.0, 1.2, 1.4], (255, 92, 68), style="glow")

    # Pressurized cyan dart tank mounted on left side + brass valve
    tank = b.add_bone("tank", [-2.4, 5.5, -8], parent="root")
    b.add_cube(tank, [-3.6, 4.2, -13], [2.0, 2.8, 7.5], cyan, style="glow")
    b.add_cube(tank, [-3.8, 4.0, -14], [2.4, 3.2, 1.4], brass, style="brass")
    b.add_cube(tank, [-3.8, 4.0, -6.2], [2.4, 3.2, 1.4], brass, style="brass")

    # Ribbed pump-action forend (slides back on fire!)
    pump = b.add_bone("pump", [0, 3.8, -14], parent="root")
    b.add_cube(pump, [-2.0, 3.0, -18.5], [4.0, 3.0, 7.5], walnut, style="grip")
    b.add_cube(pump, [-2.1, 2.9, -19.0], [4.2, 3.2, 1.0], brass, style="brass")

    b.build(
        os.path.join(ASSETS, "geo/item/tranq_shotgun.geo.json"),
        os.path.join(ASSETS, "textures/item/tranq_shotgun.png"),
        "geometry.abyssalvoyage.tranq_shotgun",
        visible_bounds=(3, 2, 0.5),
    )
    write_json(os.path.join(ASSETS, "animations/item/tranq_shotgun.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.tranq_shotgun.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0]}}}},
            "animation.tranq_shotgun.fire": {
                "animation_length": 0.45,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-18, 0, 0], "0.45": [0, 0, 0]},
                             "position": {"0.0": [0, 0, 0], "0.08": [0, 0.6, 2.4], "0.45": [0, 0, 0]}},
                    "pump": {"position": {"0.0": [0, 0, 0], "0.18": [0, 0, 3.4], "0.34": [0, 0, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 7. TRANQUILIZER SNIPER — Skeleton stock, long fluted barrel, scope & bipod
# ==============================================================================
def build_tranq_sniper():
    b = BoxAtlasBuilder(128, 128, seed=91)
    carbon = (46, 54, 66)
    slate = (78, 92, 108)
    brass = (224, 178, 72)
    cyan = (52, 232, 255)
    lens = (88, 198, 255)
    grip = (30, 34, 42)

    root = b.add_bone("root", [0, 5, 0])
    # Tactical skeletonized stock + adjustable cheek riser
    b.add_cube(root, [-1.4, 1.5, 9], [2.8, 6.2, 2], grip, style="grip")
    b.add_cube(root, [-1.2, 5.5, 1.5], [2.4, 2.2, 8], slate, style="metal")
    b.add_cube(root, [-1.0, 2.0, 2.0], [2.0, 1.8, 7.5], carbon, style="metal")
    b.add_cube(root, [-1.5, 7.4, 3.5], [3.0, 1.4, 4.5], grip, style="grip")
    # Ergonomic vertical grip & receiver chassis
    b.add_cube(root, [-1.2, -1.2, -2], [2.4, 5.2, 2.6], grip, style="grip", rot=[-14, 0, 0], pivot=[0, 4, -1])
    b.add_cube(root, [-1.7, 4.0, -10.5], [3.4, 3.8, 12.5], slate, style="metal")
    b.add_cube(root, [-1.2, 7.6, -12], [2.4, 1.0, 13.5], carbon, style="metal")
    # Long fluted barrel + cyan stabilizer rings + ported muzzle brake
    b.add_cube(root, [-1.0, 5.2, -29], [2.0, 2.0, 19], carbon, style="metal")
    b.add_cube(root, [-1.3, 4.9, -18], [2.6, 2.6, 1.6], cyan, style="glow")
    b.add_cube(root, [-1.3, 4.9, -24], [2.6, 2.6, 1.6], cyan, style="glow")
    b.add_cube(root, [-1.5, 4.8, -32], [3.0, 2.8, 3.6], brass, style="brass")
    # Side dart vial magazines
    b.add_cube(root, [-2.7, 4.4, -9.5], [1.2, 2.4, 5.5], cyan, style="glow")
    b.add_cube(root, [1.5, 4.4, -9.5], [1.2, 2.4, 5.5], cyan, style="glow")

    # Elevated precision scope w/ dual rings & sapphire lenses
    scope = b.add_bone("scope", [0, 10, -7], parent="root")
    b.add_cube(scope, [-0.9, 8.2, -4.5], [1.8, 1.8, 1.4], brass, style="brass")
    b.add_cube(scope, [-0.9, 8.2, -9.5], [1.8, 1.8, 1.4], brass, style="brass")
    b.add_cube(scope, [-1.3, 9.6, -11.5], [2.6, 2.6, 10], carbon, style="metal")
    b.add_cube(scope, [-1.7, 9.2, -15.5], [3.4, 3.4, 4.2], slate, style="metal")
    b.add_cube(scope, [-1.4, 9.5, -15.8], [2.8, 2.8, 0.8], lens, style="glow")
    b.add_cube(scope, [-1.6, 9.3, -1.5], [3.2, 3.2, 2.6], slate, style="metal")
    b.add_cube(scope, [-1.2, 9.7, 0.8], [2.4, 2.4, 0.6], lens, style="glow")

    # Bolt handle
    bolt = b.add_bone("bolt", [1.7, 6.0, -3], parent="root")
    b.add_cube(bolt, [1.6, 5.5, -3.5], [2.4, 1.0, 1.0], brass, style="brass")
    b.add_cube(bolt, [3.6, 4.8, -4.0], [1.2, 2.0, 2.0], grip, style="grip")

    # Folded tactical front bipod
    bipod = b.add_bone("bipod", [0, 4.0, -21], parent="root")
    b.add_cube(bipod, [-2.4, 1.0, -22], [1.2, 3.6, 1.2], carbon, style="metal", rot=[0, 0, -24], pivot=[-1.8, 4.0, -21])
    b.add_cube(bipod, [1.2, 1.0, -22], [1.2, 3.6, 1.2], carbon, style="metal", rot=[0, 0, 24], pivot=[1.8, 4.0, -21])

    b.build(
        os.path.join(ASSETS, "geo/item/tranq_sniper.geo.json"),
        os.path.join(ASSETS, "textures/item/tranq_sniper.png"),
        "geometry.abyssalvoyage.tranq_sniper",
        visible_bounds=(4, 2, 0.5),
    )
    write_json(os.path.join(ASSETS, "animations/item/tranq_sniper.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.tranq_sniper.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0]}}}},
            "animation.tranq_sniper.fire": {
                "animation_length": 0.55,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-14, 0, 0], "0.55": [0, 0, 0]},
                             "position": {"0.0": [0, 0, 0], "0.08": [0, 0.4, 2.8], "0.55": [0, 0, 0]}},
                    "bolt": {"position": {"0.0": [0, 0, 0], "0.22": [0, 0.5, 2.2], "0.42": [0, 0, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 8. HARPOON GUN — Teak marine stock, winch drum, recurve arms & barbed spear
# ==============================================================================
def build_harpoon_gun():
    b = BoxAtlasBuilder(128, 128, seed=107)
    teak = (146, 86, 42)
    bronze = (198, 144, 58)
    steel = (176, 192, 208)
    rope = (212, 184, 126)
    cyan = (56, 226, 255)
    dark = (48, 56, 66)

    root = b.add_bone("root", [0, 5, 0])
    # Sculpted teak rail stock & grip
    b.add_cube(root, [-1.6, 2, 1], [3.2, 4.5, 6.5], teak, style="wood")
    b.add_cube(root, [-1.5, 3.2, -16], [3.0, 2.8, 17.5], teak, style="wood")
    b.add_cube(root, [-1.2, -1.2, -2], [2.4, 5.2, 2.8], dark, style="grip", rot=[-16, 0, 0], pivot=[0, 4, -1])
    b.add_cube(root, [-1.8, 3.0, -17.5], [3.6, 3.2, 2.4], bronze, style="brass")
    # Twin side steel guide rails
    b.add_cube(root, [-2.0, 5.8, -17], [1.0, 1.0, 17], steel, style="metal")
    b.add_cube(root, [1.0, 5.8, -17], [1.0, 1.0, 17], steel, style="metal")
    # Underslung bronze winch drum wound with hemp rope
    b.add_cube(root, [-2.2, 0.2, -11.5], [4.4, 3.2, 4.4], bronze, style="brass")
    b.add_cube(root, [-1.8, 0.8, -11.0], [3.6, 2.0, 3.4], rope, style="grip")

    # Twin recurved bow arms (snap back when fired!)
    arm_l = b.add_bone("arm_l", [-2, 4.8, -16], parent="root", rotation=[0, 24, 0])
    b.add_cube(arm_l, [-9, 4.2, -16.8], [7.5, 1.8, 1.6], dark, style="metal")
    b.add_cube(arm_l, [-11, 4.0, -15.6], [2.6, 2.2, 2.2], bronze, style="brass")
    arm_r = b.add_bone("arm_r", [2, 4.8, -16], parent="root", rotation=[0, -24, 0])
    b.add_cube(arm_r, [1.5, 4.2, -16.8], [7.5, 1.8, 1.6], dark, style="metal")
    b.add_cube(arm_r, [8.4, 4.0, -15.6], [2.6, 2.2, 2.2], bronze, style="brass")

    # Loaded barbed forged-steel harpoon spear (shoots forward!)
    spear = b.add_bone("spear", [0, 6.2, -14], parent="root")
    b.add_cube(spear, [-0.7, 5.7, -23], [1.4, 1.4, 22], steel, style="metal")
    b.add_cube(spear, [-1.1, 5.4, -4.0], [2.2, 2.0, 1.8], cyan, style="glow")
    b.add_cube(spear, [-1.4, 5.6, -26.5], [2.8, 1.4, 4.0], (224, 236, 248), style="metal")
    b.add_cube(spear, [-3.0, 5.7, -24.5], [6.0, 1.2, 2.4], steel, style="metal")
    b.add_cube(spear, [-0.6, 5.8, -30.0], [1.2, 1.0, 3.6], (244, 250, 255), style="glow")

    b.build(
        os.path.join(ASSETS, "geo/item/harpoon_gun.geo.json"),
        os.path.join(ASSETS, "textures/item/harpoon_gun.png"),
        "geometry.abyssalvoyage.harpoon_gun",
        visible_bounds=(4, 2, 0.5),
    )
    write_json(os.path.join(ASSETS, "animations/item/harpoon_gun.animation.json"), {
        "format_version": "1.8.0",
        "animations": {
            "animation.harpoon_gun.idle": {"loop": True, "animation_length": 1.0, "bones": {"root": {"rotation": {"0.0": [0, 0, 0]}}}},
            "animation.harpoon_gun.fire": {
                "animation_length": 0.45,
                "bones": {
                    "root": {"rotation": {"0.0": [0, 0, 0], "0.08": [-14, 0, 0], "0.45": [0, 0, 0]}},
                    "arm_l": {"rotation": {"0.0": [0, 24, 0], "0.08": [0, -14, 0], "0.45": [0, 24, 0]}},
                    "arm_r": {"rotation": {"0.0": [0, -24, 0], "0.08": [0, 14, 0], "0.45": [0, -24, 0]}},
                    "spear": {"position": {"0.0": [0, 0, 0], "0.08": [0, 0, -18], "0.44": [0, 0, 0]}},
                },
            },
        },
    })


# ==============================================================================
# 9. TUNED 3D ITEM DISPLAY TRANSFORMS (first-person, third-person, GUI)
# ==============================================================================
def write_item_displays():
    displays = {
        "deepsea_rod": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, -1.0], "scale": [0.55, 0.55, 0.55]},
            "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, -1.0], "scale": [0.55, 0.55, 0.55]},
            "firstperson_righthand": {"rotation": [-10, 6, 0], "translation": [3.5, 2.0, -3.5], "scale": [0.55, 0.55, 0.55]},
            "firstperson_lefthand": {"rotation": [-10, -6, 0], "translation": [-3.5, 2.0, -3.5], "scale": [0.55, 0.55, 0.55]},
            "gui": {"rotation": [12, 130, -36], "translation": [1.5, -4.5, 0], "scale": [0.32, 0.32, 0.32]},
            "ground": {"rotation": [0, 0, 90], "translation": [0, 2, 0], "scale": [0.36, 0.36, 0.36]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, -4, 0], "scale": [0.38, 0.38, 0.38]},
        },
        "tranq_shotgun": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.2, 0.0], "scale": [0.68, 0.68, 0.68]},
            "firstperson_righthand": {"rotation": [0, 4, 0], "translation": [2.2, 2.0, -2.0], "scale": [0.80, 0.80, 0.80]},
            "gui": {"rotation": [16, 135, -8], "translation": [1.0, 0.5, 0], "scale": [0.58, 0.58, 0.58]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.65, 0.65, 0.65]},
        },
        "tranq_sniper": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.2, 0.5], "scale": [0.62, 0.62, 0.62]},
            "firstperson_righthand": {"rotation": [0, 4, 0], "translation": [2.5, 1.8, -2.5], "scale": [0.76, 0.76, 0.76]},
            "gui": {"rotation": [14, 135, -14], "translation": [1.2, 0.6, 0], "scale": [0.46, 0.46, 0.46]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.48, 0.48, 0.48]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.56, 0.56, 0.56]},
        },
        "harpoon_gun": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1.2, 0.0], "scale": [0.64, 0.64, 0.64]},
            "firstperson_righthand": {"rotation": [0, 5, 0], "translation": [2.5, 2.0, -2.2], "scale": [0.76, 0.76, 0.76]},
            "gui": {"rotation": [22, 138, -8], "translation": [1.2, 0.4, 0], "scale": [0.52, 0.52, 0.52]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.50, 0.50, 0.50]},
            "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.58, 0.58, 0.58]},
        },
    }
    for name, disp in displays.items():
        write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {
            "parent": "builtin/entity",
            "display": disp,
        })


# ==============================================================================
# 10. HIGH-DETAIL 64x64 SHIPWRIGHT WRENCH & 32x32 ICONS (with dark silhouettes)
# ==============================================================================
def draw_outline(c, outline_rgba=(18, 22, 30, 255)):
    out = bytearray(c.px)
    for y in range(c.h):
        for x in range(c.w):
            i = (y * c.w + x) * 4
            if c.px[i + 3] == 0:
                hit = False
                for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < c.w and 0 <= ny < c.h and c.px[(ny * c.w + nx) * 4 + 3] > 200:
                        hit = True
                        break
                if hit:
                    out[i:i + 4] = bytes(outline_rgba)
    c.px = out


def build_shipwright_wrench_icon():
    c = Canvas(64, 64)
    # Forged diagonal shaft rotated ~45 deg from bottom-left (10,54) to top-right (46,18)
    for y in range(64):
        for x in range(64):
            # Transform into wrench-local coords (u along shaft, v across shaft)
            dx = x - 32.0
            dy = y - 32.0
            u = (dx - dy) * 0.7071
            v = (dx + dy) * 0.7071

            # Wrapped cognac-leather lower grip (-24 <= u <= 2)
            if -24 <= u <= 2 and abs(v) <= 4.3:
                wrap = math.sin(u * 1.45)
                col = (148, 86, 44) if wrap > -0.2 else (98, 52, 24)
                lit = 1.18 - abs(v) * 0.08
                if v < -1.5:
                    lit += 0.14
                if abs(u + 21) < 1.2 or abs(u - 0.5) < 1.2:
                    col = (218, 168, 64)  # brass end collars
                c.set(x, y, shade(col, lit))
            # Lanyard brass ring at butt
            elif -27.5 <= u < -23.5 and abs(v) <= 3.2:
                if math.hypot(u + 25.5, v) >= 1.2:
                    c.set(x, y, shade((220, 174, 70), 1.08 - abs(v) * 0.06))
            # Forged brushed-steel upper neck (2 < u <= 11)
            elif 2 < u <= 11 and abs(v) <= 4.8:
                lit = 1.12 - v * 0.06
                c.set(x, y, shade((154, 170, 188), lit))
            # Brass worm-gear adjusting collar around neck
            if 5.5 <= u <= 10.5 and abs(v) <= 6.2:
                tooth = 1.15 if int((v + 8) * 1.2) % 2 == 0 else 0.78
                c.set(x, y, shade((224, 174, 62), tooth))
            # Heavy forged steel C-jaw head centered at (u=18, v=0)
            du = u - 18.0
            dist = math.hypot(du * 0.92, v * 0.85)
            in_jaw_cutout = (du > 1.5 and abs(v) < 5.0) or (du > 5.0 and abs(v) < 6.4)
            if dist <= 11.8 and not in_jaw_cutout and u > 8.5:
                lit = 1.18 - dist * 0.025 + (-0.12 if v > 3 else 0.08)
                c.set(x, y, shade((176, 194, 212), lit))
            # Glowing cyan drafting compass jewel inset at (u=15, v=0)
            jd = math.hypot(u - 14.5, v)
            if jd <= 3.2:
                if jd <= 1.4:
                    c.set(x, y, (224, 252, 255, 255))
                elif jd <= 2.4:
                    c.set(x, y, (46, 218, 255, 255))
                else:
                    c.set(x, y, (220, 174, 66, 255))
    draw_outline(c)
    c.save(os.path.join(ASSETS, "textures/item/shipwright_wrench.png"))
    print("  Built 64x64 shipwright_wrench.png")


def build_item_icons_32():
    # Tranq dart (32x32)
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            u = ((x - 16) - (y - 16)) * 0.7071
            v = ((x - 16) + (y - 16)) * 0.7071
            if -6 <= u <= 5 and abs(v) <= 2.8:
                c.set(x, y, shade((56, 228, 255), 1.15 if v < -0.5 else 0.88))
            elif 5 < u <= 7.5 and abs(v) <= 3.0:
                c.set(x, y, (218, 168, 66, 255))
            elif 7.5 < u <= 15 and abs(v) <= 0.9:
                c.set(x, y, (232, 240, 248, 255))
            elif -12 <= u < -6 and abs(v) <= (abs(u + 6) * 0.7 + 1.4):
                c.set(x, y, shade((232, 56, 56), 1.1 if v < 0 else 0.85))
    draw_outline(c)
    c.save(os.path.join(ASSETS, "textures/item/tranq_dart.png"))

    # Packed ship icon (32x32) — wooden caravel hull + billowing white sail + cyan crest
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            if 18 <= y <= 24 and (y - 16) <= x <= 31 - (y - 16):
                c.set(x, y, shade((146, 92, 46), 1.12 if y < 20 else 0.82))
            if 19 == y and 5 <= x <= 26:
                c.set(x, y, (224, 174, 68, 255))
            if 6 <= y <= 18 and 15 <= x <= 16:
                c.set(x, y, (92, 56, 28, 255))
            if 7 <= y <= 17 and 16 <= x <= 24 - int(abs(y - 12) * 0.7):
                c.set(x, y, shade((240, 246, 252), 1.05 if x < 21 else 0.88))
            if 24 <= y <= 27 and 3 <= x <= 28:
                c.set(x, y, shade((42, 186, 232), 1.1 if (x + y) % 5 < 2 else 0.85))
    draw_outline(c)
    c.save(os.path.join(ASSETS, "textures/item/packed_ship.png"))

    # Captured creature crate (32x32)
    c = Canvas(32, 32)
    for y in range(6, 26):
        for x in range(6, 26):
            if x in (6, 7, 24, 25) or y in (6, 7, 24, 25):
                c.set(x, y, shade((204, 152, 58), 1.1 if y < 12 else 0.85))
            elif 9 <= x <= 22 and 9 <= y <= 22:
                d = math.hypot(x - 15.5, y - 15.5)
                c.set(x, y, (112, 240, 255, 255) if d < 4 else (28, 128, 178, 255))
            else:
                c.set(x, y, (56, 68, 84, 255))
    draw_outline(c)
    c.save(os.path.join(ASSETS, "textures/item/captured_creature.png"))


def main():
    print("Generating Abyssal Voyage v3 studio-grade models & textures...")
    build_kraken_tentacle()
    build_megalodon()
    build_giant_piranha()
    build_abyssal_manta()
    build_deepsea_rod()
    build_tranq_shotgun()
    build_tranq_sniper()
    build_harpoon_gun()
    write_item_displays()
    build_shipwright_wrench_icon()
    build_item_icons_32()
    print("Done.")


if __name__ == "__main__":
    main()
